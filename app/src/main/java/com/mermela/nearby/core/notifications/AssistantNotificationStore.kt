package com.mermela.nearby.core.notifications

import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import com.mermela.nearby.R
import com.mermela.nearby.data.ClientEvent
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Process-wide bus for "new assistant message" notifications. Surfaces
 * outside the assistant sheet (bottom nav, in-app banner) observe this
 * to decide whether to nudge the user.
 *
 * Lifecycle: @Singleton. The store outlives the [com.mermela.nearby.ui.screens.home.AssistantViewModel]
 * (which is per-nav-entry) so state survives navigating away from the
 * Discover tab and back.
 *
 * Producers:
 *   - AssistantViewModel pushes via [notifyNewAssistantMessage] when a
 *     streamed assistant text block completes.
 *
 * Consumers:
 *   - [unread] — observed by NearByBottomBar (Discover-tab dot) and
 *     AssistantSheetHeader (collapsed-header dot).
 *   - [bannerEvents] — observed by [AssistantNotificationBanner]; one
 *     event = one slide-in nudge. Banner self-filters by current route
 *     (only shown when off the Discover tab).
 *   - [pendingExpand] — banner tap sets this; AssistantSurface collects
 *     it and animates the chat sheet to Full so the user lands on the
 *     latest message.
 *
 * Mark-seen:
 *   - AssistantSurface calls [markSeen] whenever the sheet enters Full.
 *     That's the single point where "user is actually looking at the
 *     thread" is true — collapsed-on-Discover doesn't count, and a
 *     banner tap drops you into Full anyway via [requestExpand].
 */
@Singleton
class AssistantNotificationStore @Inject constructor(
    @ApplicationContext private val context: Context,
) {

    private val _unread = MutableStateFlow(false)
    val unread: StateFlow<Boolean> = _unread.asStateFlow()

    // Short notification chime for "new assistant message" events.
    // SoundPool (vs. MediaPlayer) is the right call for short UI cues:
    // pre-decoded buffer, no per-play file open, near-zero latency.
    // setMaxStreams(1) means rapid back-to-back replies don't overlap
    // — the latest play wins. USAGE_NOTIFICATION routes through the
    // device's notification stream so silent / vibrate mode mutes it
    // the same way as system notifications would.
    private val soundPool: SoundPool by lazy {
        val attrs = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_NOTIFICATION)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()
        SoundPool.Builder()
            .setMaxStreams(1)
            .setAudioAttributes(attrs)
            .build()
    }

    private var soundId: Int = 0
    @Volatile private var soundReady: Boolean = false

    init {
        soundId = soundPool.load(context, R.raw.notification_sound, 1)
        soundPool.setOnLoadCompleteListener { _, _, status ->
            soundReady = (status == 0)
        }
    }

    private val _bannerEvents = MutableSharedFlow<BannerEvent>(
        replay = 0,
        extraBufferCapacity = 4,
        onBufferOverflow = BufferOverflow.DROP_OLDEST,
    )
    val bannerEvents: SharedFlow<BannerEvent> = _bannerEvents.asSharedFlow()

    private val _pendingExpand = MutableSharedFlow<Unit>(
        replay = 0,
        extraBufferCapacity = 1,
        onBufferOverflow = BufferOverflow.DROP_OLDEST,
    )
    val pendingExpand: SharedFlow<Unit> = _pendingExpand.asSharedFlow()

    // Client-action events from anywhere in the app routed back to
    // AssistantViewModel for dispatch (e.g. PlaceDetailsScreen fires
    // a "viewing_place" event so the assistant can offer similar
    // nearby suggestions without that screen needing access to chat
    // state). The VM collects this flow in its init and posts each
    // event as a chat-less turn — the assistant reply lands via the
    // normal SSE path and the new-message banner / dot / chime fire
    // naturally.
    //
    // extraBufferCapacity = 4 + DROP_OLDEST: rapid-fire events from
    // the same screen (e.g. user pages quickly through a list of
    // places) don't queue indefinitely; the most-recent action wins.
    private val _clientEvents = MutableSharedFlow<ClientEvent>(
        replay = 0,
        extraBufferCapacity = 4,
        onBufferOverflow = BufferOverflow.DROP_OLDEST,
    )
    val clientEvents: SharedFlow<ClientEvent> = _clientEvents.asSharedFlow()

    /**
     * Called when an assistant text block finishes streaming. Sets the
     * unread bit and emits a banner event — receivers decide whether to
     * actually surface anything based on their own visibility state.
     *
     * Note: chime is no longer fired here. The chime fires earlier, on
     * the FIRST delta of an assistant text block (see VM), so the sound
     * coincides with the message appearing rather than with it finishing
     * — Mert: "mesaj gelirken sound oynamalı". If the chime stayed
     * here it would play after the user already read most of the text.
     *
     * [preview] is the full body of the finished block; banner truncates
     * to a single line at render time.
     */
    fun notifyNewAssistantMessage(preview: String) {
        _unread.value = true
        _bannerEvents.tryEmit(BannerEvent(preview = preview))
    }

    /**
     * Fires the notification chime — always, regardless of which
     * surface is on screen (Mert spec: "her yerde bu ses çıkabilir"
     * including while the chat is open). If the SoundPool hasn't
     * finished loading yet (first turn after cold start, very
     * narrow window) the play is a no-op rather than blocking.
     */
    fun playChime() {
        if (!soundReady) return
        soundPool.play(soundId, 1f, 1f, 1, 0, 1f)
    }

    /** User saw the latest message — the sheet is now at Full. */
    fun markSeen() {
        if (_unread.value) _unread.value = false
    }

    /**
     * Banner tap → request the sheet to expand. AssistantSurface
     * collects this and animates to Full. No-op if the surface isn't
     * currently composed; the navigate-to-Discover that the banner tap
     * also fires brings the surface into composition, and the SharedFlow
     * replay is 0 so a stale request from before composition doesn't
     * suddenly fire.
     */
    fun requestExpand() {
        _pendingExpand.tryEmit(Unit)
    }

    // Same-target cooldown so revisiting the same place repeatedly
    // doesn't carpet-bomb the chat with the same assistant intro.
    // Keyed on type + placeId; 5-minute window per key. Different
    // places (or different action types on the same place) bypass
    // the gate. Map grows over a session — bounded by total unique
    // places the user visits, so fine without explicit eviction for
    // v0 usage volumes.
    private val lastFiredAt = mutableMapOf<String, Long>()

    @Volatile private var viewingPlaceCount = 0

    /**
     * Any screen can call this to ask the assistant to react to a
     * non-text user action (e.g. picking a place, opening a place
     * detail). Routed to [AssistantViewModel] via [clientEvents];
     * the VM owns chat state so it's the single dispatch point. If
     * the VM isn't currently alive (very first session, user hasn't
     * visited the Discover tab yet) the event silently drops — an
     * acceptable v0 trade-off for not having to wire a stand-alone
     * dispatcher with its own SSE collect.
     *
     * Dedup: if the same (type, placeId) fired within the last
     * [EVENT_COOLDOWN_MS], the call is a no-op. Without this,
     * navigating in/out of the same PlaceDetails (e.g. user toggles
     * back from saved → details → back → details) triggers the same
     * "az önce X'e bakıyorsun" reply over and over and floods the
     * chat. Events with a null placeId aren't deduped (different
     * call-sites would collide).
     *
     * Throttle: `viewing_place` events fire only on every Nth distinct
     * open (1st, 4th, 7th, …). The assistant nudging on every single
     * place detail open felt noisy — Mert wanted breathing room. Other
     * event types pass through untouched.
     */
    fun fireClientEvent(event: ClientEvent) {
        val placeId = event.placeId
        if (placeId != null) {
            val key = "${event.type}:$placeId"
            val now = System.currentTimeMillis()
            val last = lastFiredAt[key]
            if (last != null && now - last < EVENT_COOLDOWN_MS) return
            lastFiredAt[key] = now
        }

        if (event.type == VIEWING_PLACE_EVENT) {
            val nth = ++viewingPlaceCount
            if (nth % VIEWING_PLACE_THROTTLE != 1) return
        }

        _clientEvents.tryEmit(event)
    }

    /**
     * Settings → "Asistan geçmişimi temizle" success → wipe in-memory
     * VM state too so the next sheet open looks like a fresh install.
     * Cross-VM signal (Settings VM ≠ Assistant VM) goes through the
     * @Singleton store.
     */
    private val _historyResetEvents = MutableSharedFlow<Unit>(
        replay = 0,
        extraBufferCapacity = 1,
        onBufferOverflow = BufferOverflow.DROP_OLDEST,
    )
    val historyResetEvents: SharedFlow<Unit> = _historyResetEvents.asSharedFlow()

    fun fireHistoryReset() {
        _historyResetEvents.tryEmit(Unit)
    }

    private val _roamStateChangedEvents = MutableSharedFlow<Unit>(
        replay = 0,
        extraBufferCapacity = 1,
        onBufferOverflow = BufferOverflow.DROP_OLDEST,
    )
    val roamStateChangedEvents: SharedFlow<Unit> = _roamStateChangedEvents.asSharedFlow()

    fun fireRoamStateChanged() {
        _roamStateChangedEvents.tryEmit(Unit)
    }

    private companion object {
        const val EVENT_COOLDOWN_MS = 5L * 60L * 1000L
        const val VIEWING_PLACE_EVENT = "viewing_place"
        const val VIEWING_PLACE_THROTTLE = 3
    }
}

/** One slide-in banner per emission. */
data class BannerEvent(val preview: String)

@EntryPoint
@InstallIn(SingletonComponent::class)
interface AssistantNotificationStoreEntryPoint {
    fun assistantNotificationStore(): AssistantNotificationStore
}

/**
 * Composable accessor for the [AssistantNotificationStore] singleton.
 * Use this from anywhere in the UI tree that needs to read the store
 * without going through a ViewModel — e.g. NearByBottomBar (no VM) or
 * AssistantNotificationBanner (lives at the app shell, not tied to a
 * destination's VM).
 */
@Composable
fun rememberAssistantNotificationStore(): AssistantNotificationStore {
    val context = LocalContext.current
    return remember(context) {
        EntryPointAccessors.fromApplication(
            context.applicationContext,
            AssistantNotificationStoreEntryPoint::class.java,
        ).assistantNotificationStore()
    }
}
