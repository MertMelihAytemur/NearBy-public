package com.mermela.nearby.core.roam

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.location.Location
import android.os.IBinder
import android.os.Looper
import android.os.SystemClock
import android.widget.RemoteViews
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationCallback
import com.google.android.gms.location.LocationRequest
import com.google.android.gms.location.LocationResult
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.mermela.nearby.MainActivity
import com.mermela.nearby.R
import com.mermela.nearby.core.notifications.AssistantNotificationStore
import com.mermela.nearby.data.roam.RoamRepository
import com.mermela.nearby.data.roam.RoamRouteLocalRepository
import com.mermela.nearby.data.remote.dto.nearby.RoamPingPoint
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.DelicateCoroutinesApi
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.GlobalScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import timber.log.Timber
import java.time.Duration
import java.time.Instant
import java.util.concurrent.CopyOnWriteArrayList
import javax.inject.Inject

@AndroidEntryPoint
class RoamSessionService : Service() {

    @Inject lateinit var repository: RoamRepository
    @Inject lateinit var routeStore: RoamRouteLocalRepository
    @Inject lateinit var notificationStore: AssistantNotificationStore

    private val scope = CoroutineScope(Dispatchers.Default + SupervisorJob())
    private val pingBuffer = CopyOnWriteArrayList<RoamPingPoint>()
    private val flushMutex = Mutex()
    private var flushJob: Job? = null
    private var tickJob: Job? = null

    private var sessionId: String? = null
    private var endsAtIso: String? = null
    private var plannedDurationMin: Int = 0
    private var discoveryCount: Int = 0
    private var pointSeq: Int = 0
    private var fusedClient: FusedLocationProviderClient? = null
    private var locationCallback: LocationCallback? = null
    private var userDismissedAtMs: Long = 0L

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        Timber.i("[roam-svc] onCreate")
        fusedClient = LocationServices.getFusedLocationProviderClient(this)
        ensureChannel(this)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val action = intent?.action
        Timber.i("[roam-svc] onStartCommand action=$action sid=${intent?.getStringExtra(EXTRA_SESSION_ID)}")
        when (action) {
            ACTION_START -> {
                val sid = intent.getStringExtra(EXTRA_SESSION_ID)
                val ends = intent.getStringExtra(EXTRA_ENDS_AT_ISO)
                if (sid.isNullOrBlank() || ends.isNullOrBlank()) {
                    Timber.w("[roam-svc] ACTION_START missing extras — stopSelf")
                    stopSelf()
                    return START_NOT_STICKY
                }
                startRoam(sid, ends)
            }
            ACTION_STOP -> stopRoam(callServerStop = true, reason = "action_stop")
            ACTION_NOTIF_DISMISSED -> {
                userDismissedAtMs = System.currentTimeMillis()
                Timber.i("[roam-svc] notif dismissed by user — grace ${NOTIF_DISMISS_GRACE_MS}ms")
            }
            else -> {
                Timber.w("[roam-svc] unknown action=$action — stopSelf")
                stopSelf()
            }
        }
        return START_STICKY
    }

    private fun startRoam(sid: String, ends: String) {
        if (sessionId == sid) return
        sessionId = sid
        endsAtIso = ends
        discoveryCount = 0
        pointSeq = 0
        plannedDurationMin = runCatching {
            val now = Instant.now()
            val end = Instant.parse(ends)
            Duration.between(now, end).toMinutes().toInt().coerceAtLeast(1)
        }.getOrDefault(60)
        startForegroundCompat(buildNotification(remainingMinutes()))

        val startedAtMillis = System.currentTimeMillis()
        val endsAtMillis = runCatching { Instant.parse(ends).toEpochMilli() }
            .getOrDefault(startedAtMillis + plannedDurationMin * 60_000L)
        scope.launch {
            runCatching {
                routeStore.startRoute(sid, startedAtMillis, endsAtMillis, plannedDurationMin)
            }.onFailure { Timber.w(it, "[roam-svc] local startRoute failed") }
        }

        startLocationUpdates()
        scheduleFlushLoop()
        scheduleTickLoop()
        Timber.i("[roam-svc] started session=$sid endsAt=$ends")
    }

    private fun stopRoam(callServerStop: Boolean, reason: String = "unknown") {
        val sid = sessionId
        Timber.i("[roam-svc] stopRoam reason=$reason serverStop=$callServerStop sid=$sid")
        flushJob?.cancel(); flushJob = null
        tickJob?.cancel(); tickJob = null
        stopLocationUpdates()
        sessionId = null
        endsAtIso = null
        discoveryCount = 0

        if (callServerStop && sid != null) {
            // GlobalScope on purpose: our service `scope` is about to be
            // cancelled by onDestroy → without an app-scoped launcher
            // the stop request gets cut mid-flight, leaving the session
            // ACTIVE on the server and the profile UI stale on the next
            // app open. GlobalScope coroutine lives as long as the
            // process, which is plenty long enough for one POST.
            @OptIn(DelicateCoroutinesApi::class)
            GlobalScope.launch(Dispatchers.IO) {
                runCatching { repository.stop(sid) }
                    .onSuccess { Timber.i("[roam-svc] server stop ok for $sid") }
                    .onFailure { Timber.w(it, "[roam-svc] server stop failed") }
            }
        }

        if (sid != null) {
            @OptIn(DelicateCoroutinesApi::class)
            GlobalScope.launch(Dispatchers.IO) {
                runCatching { routeStore.finalizeRoute(sid) }
                    .onFailure { Timber.w(it, "[roam-svc] local finalizeRoute failed") }
                runCatching {
                    repository.timeline(sid).getOrNull()?.let { resp ->
                        routeStore.saveDiscoveries(sid, resp.discoveries)
                    }
                }.onFailure { Timber.w(it, "[roam-svc] local discovery snapshot failed") }
            }
        }
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
        runCatching { notificationStore.fireRoamStateChanged() }
        Timber.i("[roam-svc] stopped (serverStop=$callServerStop reason=$reason)")
    }

    private fun startLocationUpdates() {
        val client = fusedClient ?: return
        val granted = ContextCompat.checkSelfPermission(
            this, Manifest.permission.ACCESS_FINE_LOCATION,
        ) == PackageManager.PERMISSION_GRANTED
        if (!granted) {
            Timber.w("[roam-svc] missing FINE_LOCATION — stopping service")
            stopRoam(callServerStop = false, reason = "missing_fine_location")
            return
        }
        val request = LocationRequest.Builder(Priority.PRIORITY_BALANCED_POWER_ACCURACY, LOCATION_INTERVAL_MS)
            .setMinUpdateIntervalMillis(LOCATION_FASTEST_MS)
            .setMinUpdateDistanceMeters(MIN_UPDATE_DISTANCE_M)
            .setWaitForAccurateLocation(false)
            .build()
        val callback = object : LocationCallback() {
            override fun onLocationResult(result: LocationResult) {
                var accepted = 0
                var rejected = 0
                result.locations.forEach { loc ->
                    if (loc.accuracy > 150f) {
                        rejected++
                        return@forEach
                    }
                    pingBuffer.add(loc.toPingPoint())
                    val sid = sessionId
                    if (sid != null) {
                        val seq = pointSeq++
                        val lat = loc.latitude
                        val lng = loc.longitude
                        val acc = loc.accuracy.toDouble()
                        val ts = System.currentTimeMillis()
                        scope.launch {
                            runCatching { routeStore.appendPoint(sid, seq, lat, lng, acc, ts) }
                                .onFailure { Timber.w(it, "[roam-svc] local appendPoint failed") }
                        }
                    }
                    accepted++
                }
                Timber.i(
                    "[roam-svc] location result accepted=$accepted rejected=$rejected bufferSize=${pingBuffer.size}",
                )
            }
        }
        locationCallback = callback
        try {
            client.requestLocationUpdates(request, callback, Looper.getMainLooper())
        } catch (t: SecurityException) {
            Timber.w(t, "[roam-svc] requestLocationUpdates SecurityException")
            stopRoam(callServerStop = false, reason = "location_security_exception")
        }
    }

    private fun stopLocationUpdates() {
        val client = fusedClient ?: return
        val callback = locationCallback ?: return
        runCatching { client.removeLocationUpdates(callback) }
        locationCallback = null
    }

    private fun scheduleFlushLoop() {
        flushJob = scope.launch {
            while (isActive) {
                delay(FLUSH_INTERVAL_MS)
                flush()
            }
        }
    }

    private fun scheduleTickLoop() {
        // With the custom-layout Chronometer the notification ticks on
        // its own — we only wake here to detect expiration. Re-posting
        // every 15s would reset the chronometer's base each iteration
        // and cause visible jitter on the seconds digit.
        tickJob = scope.launch {
            while (isActive) {
                delay(NOTIF_TICK_MS)
                if (isExpired()) {
                    stopRoam(callServerStop = true, reason = "expired_tick")
                    break
                }
            }
        }
    }

    private suspend fun flush() {
        val sid = sessionId ?: run {
            Timber.d("[roam-svc] flush skipped — no sessionId")
            return
        }
        flushMutex.withLock {
            if (pingBuffer.isEmpty()) {
                Timber.d("[roam-svc] flush skipped — buffer empty")
                return
            }
            val snapshot = pingBuffer.toList()
            Timber.i("[roam-svc] flush starting count=${snapshot.size} sid=$sid")
            val outcome = runCatching { repository.ping(sid, snapshot) }
            outcome.onSuccess { result ->
                pingBuffer.removeAll(snapshot)
                val ack = result.getOrNull()
                Timber.i(
                    "[roam-svc] flush ok accepted=${ack?.accepted ?: -1} " +
                        "newDiscoveries=${ack?.newDiscoveries ?: 0} status=${ack?.sessionStatus ?: "?"}",
                )
                ack?.let {
                    if (it.sessionStatus != "active") {
                        Timber.i("[roam-svc] server says session not active (${it.sessionStatus}) — stopping")
                        stopRoam(callServerStop = false, reason = "server_status_${it.sessionStatus}")
                        return@let
                    }
                    if (it.newDiscoveries > 0) {
                        discoveryCount += it.newDiscoveries
                        refreshNotification()
                    }
                }
            }.onFailure { t ->
                Timber.w(t, "[roam-svc] flush failed (keeping ${snapshot.size} pings buffered)")
            }
        }
    }

    private fun refreshNotification() {
        if (sessionId == null) return
        val sinceDismiss = System.currentTimeMillis() - userDismissedAtMs
        if (userDismissedAtMs > 0L && sinceDismiss < NOTIF_DISMISS_GRACE_MS) {
            Timber.d("[roam-svc] refreshNotification suppressed — within ${NOTIF_DISMISS_GRACE_MS}ms grace (since=$sinceDismiss)")
            return
        }
        val nm = getSystemService(NOTIFICATION_SERVICE) as NotificationManager
        nm.notify(NOTIF_ID, buildNotification(remainingMinutes()))
    }

    private fun remainingMinutes(): Int {
        val ends = endsAtIso ?: return 0
        return runCatching {
            val until = Duration.between(Instant.now(), Instant.parse(ends))
            until.toMinutes().toInt().coerceAtLeast(0)
        }.getOrDefault(0)
    }

    private fun isExpired(): Boolean = remainingMinutes() <= 0

    private fun buildNotification(remainingMin: Int): Notification {
        val openIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val openPi = PendingIntent.getActivity(
            this, 0, openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val stopIntent = Intent(this, RoamSessionService::class.java).apply { action = ACTION_STOP }
        val stopPi = PendingIntent.getService(
            this, 1, stopIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val dismissIntent = Intent(this, RoamSessionService::class.java).apply { action = ACTION_NOTIF_DISMISSED }
        val dismissPi = PendingIntent.getService(
            this, 2, dismissIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        // Custom RemoteViews layout with a Chronometer view — this
        // gives us an OS-driven live countdown that ticks every second
        // even on Samsung One UI (where the Builder-level
        // setUsesChronometer + setChronometerCountDown flags were
        // silently dropped). Pattern matches DramaDash FcmService.
        val endsAtMs = runCatching {
            endsAtIso?.let { Instant.parse(it).toEpochMilli() }
        }.getOrNull() ?: (System.currentTimeMillis() + remainingMin * 60_000L)
        val remainingMs = (endsAtMs - System.currentTimeMillis()).coerceAtLeast(0L)
        // Chronometer base is elapsedRealtime (monotonic), not
        // currentTimeMillis. setChronometerCountDown(true) makes it
        // tick downwards from `base` toward elapsedRealtime() = 0.
        val chronoBase = SystemClock.elapsedRealtime() + remainingMs

        val body = if (discoveryCount > 0) {
            getString(R.string.roam_svc_notif_body_live_with_count, discoveryCount)
        } else {
            getString(R.string.roam_svc_notif_body_live)
        }

        val rv = RemoteViews(packageName, R.layout.notif_roam_active)
        rv.setTextViewText(R.id.notif_title, getString(R.string.roam_svc_notif_title))
        rv.setTextViewText(R.id.notif_body, body)
        rv.setChronometer(R.id.notif_chronometer, chronoBase, null, true)
        rv.setChronometerCountDown(R.id.notif_chronometer, true)

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setStyle(NotificationCompat.DecoratedCustomViewStyle())
            .setCustomContentView(rv)
            .setCustomBigContentView(rv)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_SERVICE)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setBadgeIconType(NotificationCompat.BADGE_ICON_SMALL)
            .setColor(ContextCompat.getColor(this, R.color.primary_blue))
            .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)
            .setContentIntent(openPi)
            .setDeleteIntent(dismissPi)
            .addAction(
                0,
                getString(R.string.roam_svc_notif_stop),
                stopPi,
            )
            .build()
    }

    private fun startForegroundCompat(notification: Notification) {
        startForeground(NOTIF_ID, notification)
    }

    override fun onDestroy() {
        scope.cancel()
        stopLocationUpdates()
        super.onDestroy()
    }

    private fun Location.toPingPoint(): RoamPingPoint = RoamPingPoint(
        lat = latitude,
        lng = longitude,
        accuracyM = accuracy.toDouble(),
        ts = Instant.now().toString(),
    )

    companion object {
        private const val ACTION_START = "com.mermela.nearby.roam.START"
        private const val ACTION_STOP = "com.mermela.nearby.roam.STOP"
        private const val ACTION_NOTIF_DISMISSED = "com.mermela.nearby.roam.NOTIF_DISMISSED"
        private const val EXTRA_SESSION_ID = "session_id"
        private const val EXTRA_ENDS_AT_ISO = "ends_at_iso"

        private const val NOTIF_DISMISS_GRACE_MS = 60_000L

        private const val NOTIF_ID = 4101
        // v2: bumped from IMPORTANCE_LOW (silent, easy to miss in the
        // shade) to IMPORTANCE_DEFAULT for visibility. Channel id had
        // to change because Android caches the user's channel settings
        // — an existing low-importance channel cannot be upgraded
        // server-side, only via Settings by the user.
        private const val CHANNEL_ID = "roam_active_v2"

        private const val LOCATION_INTERVAL_MS = 3 * 60 * 1000L
        private const val LOCATION_FASTEST_MS = 60 * 1000L
        private const val MIN_UPDATE_DISTANCE_M = 50f
        private const val FLUSH_INTERVAL_MS = 90 * 1000L
        // 60s expiration-check cadence. The custom RemoteViews
        // Chronometer ticks the visible countdown on its own —
        // we only wake the service to detect session end + (in
        // flush) report newly-discovered places.
        private const val NOTIF_TICK_MS = 60 * 1000L

        fun start(context: Context, sessionId: String, endsAtIso: String) {
            Timber.i("[roam-svc] Companion.start() called sid=$sessionId endsAt=$endsAtIso")
            val intent = Intent(context, RoamSessionService::class.java).apply {
                action = ACTION_START
                putExtra(EXTRA_SESSION_ID, sessionId)
                putExtra(EXTRA_ENDS_AT_ISO, endsAtIso)
            }
            ContextCompat.startForegroundService(context, intent)
        }

        fun stop(context: Context) {
            Timber.i("[roam-svc] Companion.stop() called")
            val intent = Intent(context, RoamSessionService::class.java).apply { action = ACTION_STOP }
            context.startService(intent)
        }

        fun ensureChannel(context: Context) {
            val nm = context.getSystemService(NOTIFICATION_SERVICE) as NotificationManager
            if (nm.getNotificationChannel(CHANNEL_ID) != null) return
            val channel = NotificationChannel(
                CHANNEL_ID,
                context.getString(R.string.roam_svc_channel_name),
                NotificationManager.IMPORTANCE_DEFAULT,
            ).apply {
                description = context.getString(R.string.roam_svc_channel_desc)
                setShowBadge(false)
                enableLights(false)
                enableVibration(false)
                setSound(null, null)
            }
            nm.createNotificationChannel(channel)
        }
    }
}
