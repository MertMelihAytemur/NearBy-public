package com.mermela.nearby.core.notification

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.os.Build
import androidx.core.app.NotificationCompat
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import com.mermela.nearby.MainActivity
import com.mermela.nearby.R
import com.mermela.nearby.data.remote.api.NearbyApiService
import com.mermela.nearby.data.remote.dto.nearby.RegisterFcmTokenRequest
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import timber.log.Timber
import javax.inject.Inject

@AndroidEntryPoint
class NearByFirebaseMessagingService : FirebaseMessagingService() {

    @Inject
    lateinit var apiService: NearbyApiService

    private val serviceScope = CoroutineScope(Dispatchers.IO + SupervisorJob())

    companion object {
        const val CHANNEL_ID_DISCOVERY = "nearby_discovery"
        const val CHANNEL_ID_FOOD = "nearby_food"
        const val CHANNEL_ID_ADVENTURE = "nearby_adventure"
        const val CHANNEL_ID_EVENING = "nearby_evening"

        fun createNotificationChannels(context: Context) {
            val manager = context.getSystemService(NotificationManager::class.java)

            val channels = listOf(
                NotificationChannel(
                    CHANNEL_ID_DISCOVERY,
                    context.getString(R.string.notification_channel_discovery_name),
                    NotificationManager.IMPORTANCE_DEFAULT
                ).apply {
                    description = context.getString(R.string.notification_channel_discovery_desc)
                    enableLights(true)
                    lightColor = Color.parseColor("#4285F4")
                },
                NotificationChannel(
                    CHANNEL_ID_FOOD,
                    context.getString(R.string.notification_channel_food_name),
                    NotificationManager.IMPORTANCE_DEFAULT
                ).apply {
                    description = context.getString(R.string.notification_channel_food_desc)
                    enableLights(true)
                    lightColor = Color.parseColor("#EA4335")
                },
                NotificationChannel(
                    CHANNEL_ID_ADVENTURE,
                    context.getString(R.string.notification_channel_adventure_name),
                    NotificationManager.IMPORTANCE_DEFAULT
                ).apply {
                    description = context.getString(R.string.notification_channel_adventure_desc)
                    enableLights(true)
                    lightColor = Color.parseColor("#34A853")
                },
                NotificationChannel(
                    CHANNEL_ID_EVENING,
                    context.getString(R.string.notification_channel_evening_name),
                    NotificationManager.IMPORTANCE_DEFAULT
                ).apply {
                    description = context.getString(R.string.notification_channel_evening_desc)
                    enableLights(true)
                    lightColor = Color.parseColor("#F4B400")
                }
            )

            channels.forEach { manager.createNotificationChannel(it) }
        }
    }

    override fun onNewToken(token: String) {
        super.onNewToken(token)
        Timber.d("FCM token refreshed: ${token.take(20)}...")
        // Store token locally for later registration
        getSharedPreferences("fcm_prefs", MODE_PRIVATE)
            .edit()
            .putString("fcm_token", token)
            .putBoolean("token_needs_sync", true)
            .apply()

        // Try to register immediately if we have auth
        registerTokenWithServer(token)
    }

    override fun onMessageReceived(message: RemoteMessage) {
        super.onMessageReceived(message)
        Timber.d("FCM message received: ${message.data}")

        val recommendationId = message.data["recommendationId"]
        val recType = message.data["type"]
        val roamSessionId = message.data["roamSessionId"] ?: message.data["geziSessionId"]

        val pushType = when {
            recommendationId != null -> "assistant_recommendation"
            recType == "roam_summary" -> "roam_summary"
            recType == "roam_discovery" || recType == "gezi_discovery" -> "roam_discovery"
            else -> recType ?: "morning_discovery"
        }
        val emoji = message.data["emoji"] ?: when (recType) {
            "hotels" -> "🏨"
            "flights" -> "✈️"
            "places" -> "📍"
            "roam_discovery", "gezi_discovery" -> "🧭"
            "roam_summary" -> "🗺️"
            "trip_tomorrow" -> "🎒"
            else -> "📍"
        }
        val (localizedTitle, localizedBody) = when (pushType) {
            "roam_discovery" -> {
                val count = message.data["placeCount"]?.toIntOrNull() ?: 0
                val names = message.data["placeNames"].orEmpty()
                getString(R.string.roam_push_discovery_title, count) to
                    getString(R.string.roam_push_discovery_body, names)
            }
            "roam_summary" -> {
                val count = message.data["discoveryCount"]?.toIntOrNull() ?: 0
                val titleStr = getString(R.string.roam_push_summary_title)
                val bodyStr = if (count > 0) {
                    getString(R.string.roam_push_summary_body_count, count)
                } else {
                    getString(R.string.roam_push_summary_body_zero)
                }
                titleStr to bodyStr
            }
            "trip_tomorrow" -> {
                val dest = message.data["destination"]?.takeIf { it.isNotBlank() }
                    ?: message.data["tripTitle"].orEmpty()
                getString(R.string.trip_reminder_push_title, dest) to
                    getString(R.string.trip_reminder_push_body)
            }
            "assistant_recommendation" -> {
                val count = message.data["count"]?.toIntOrNull() ?: 0
                val location = message.data["location"]
                val query = message.data["query"]
                val titleStr = when (recType) {
                    "hotels" -> getString(R.string.rec_push_hotels_title, count)
                    "flights" -> getString(R.string.rec_push_flights_title, count)
                    else -> if (!location.isNullOrBlank()) {
                        getString(R.string.rec_push_places_title_location, count, location)
                    } else {
                        getString(R.string.rec_push_places_title, count)
                    }
                }
                val bodyStr = if (!query.isNullOrBlank()) {
                    getString(R.string.rec_push_body_query, query)
                } else {
                    getString(R.string.rec_push_body_generic)
                }
                titleStr to bodyStr
            }
            else -> null to null
        }

        val title = localizedTitle
            ?: message.data["title"]
            ?: message.notification?.title
            ?: getString(R.string.notification_default_title)
        val body = localizedBody
            ?: message.data["body"]
            ?: message.notification?.body
            ?: getString(R.string.notification_default_body)
        val actionUrl = message.data["action_url"]
            ?: recommendationId?.let { "nearby://assistant/recommendation?nid=$it" }
            ?: roamSessionId?.let { "nearby://assistant/roam/session?sid=$it" }

        showCustomNotification(pushType, emoji, title, body, actionUrl)
    }

    private fun showCustomNotification(type: String, emoji: String, title: String, body: String, actionUrl: String?) {
        val channelId = when (type) {
            "morning_discovery" -> CHANNEL_ID_DISCOVERY
            "lunch_explorer" -> CHANNEL_ID_FOOD
            "afternoon_adventure" -> CHANNEL_ID_ADVENTURE
            "evening_gems" -> CHANNEL_ID_EVENING
            // v2 assistant recommendations re-use the Discovery channel
            // — no need to spin up a new system channel for what is
            // semantically the same "we found things you'll like" cue.
            "assistant_recommendation" -> CHANNEL_ID_DISCOVERY
            // Roam pushes reuse the discovery channel — semantically
            // "we found things you'll like".
            "roam_discovery", "roam_summary" -> CHANNEL_ID_DISCOVERY
            else -> CHANNEL_ID_DISCOVERY
        }

        val gradientColors = when (type) {
            "morning_discovery" -> intArrayOf(Color.parseColor("#4285F4"), Color.parseColor("#3367D6"))
            "lunch_explorer" -> intArrayOf(Color.parseColor("#EA4335"), Color.parseColor("#C62828"))
            "afternoon_adventure" -> intArrayOf(Color.parseColor("#34A853"), Color.parseColor("#1B5E20"))
            "evening_gems" -> intArrayOf(Color.parseColor("#F4B400"), Color.parseColor("#E65100"))
            // Airbnb Rausch for assistant push — matches the in-app
            // banner / Discover-tab dot brand color so the user
            // recognises it as "assistant talking" the moment it lands.
            "assistant_recommendation" -> intArrayOf(Color.parseColor("#FF385C"), Color.parseColor("#D70F4F"))
            // Roam: primary blue gradient (same as the compass icon).
            "roam_discovery", "roam_summary" -> intArrayOf(Color.parseColor("#4285F4"), Color.parseColor("#3367D6"))
            "trip_tomorrow" -> intArrayOf(Color.parseColor("#26A69A"), Color.parseColor("#00796B"))
            else -> intArrayOf(Color.parseColor("#4285F4"), Color.parseColor("#3367D6"))
        }

        val accentColor = gradientColors[0]

        // Create large icon with emoji
        val largeIcon = createEmojiIcon(emoji, gradientColors)

        // Create big picture style with gradient banner
        val bigPicture = createGradientBanner(emoji, title, body, gradientColors)

        val intent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            if (!actionUrl.isNullOrBlank()) {
                action = Intent.ACTION_VIEW
                data = Uri.parse(actionUrl)
                putExtra("notification_deep_link", actionUrl)
            }
        }
        val pendingRequestCode = ((actionUrl ?: "") + "|" + type).hashCode()
        val pendingIntent = PendingIntent.getActivity(
            this,
            pendingRequestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val notification = NotificationCompat.Builder(this, channelId)
            .setSmallIcon(R.drawable.ic_notification)
            .setLargeIcon(largeIcon)
            .setContentTitle(title)
            .setContentText(body)
            .setColor(accentColor)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .setStyle(
                NotificationCompat.BigPictureStyle()
                    .bigPicture(bigPicture)
                    .bigLargeIcon(null as Bitmap?)
            )
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setCategory(NotificationCompat.CATEGORY_RECOMMENDATION)
            .build()

        val manager = getSystemService(NotificationManager::class.java)
        manager.notify(type.hashCode(), notification)
    }

    private fun createEmojiIcon(emoji: String, gradientColors: IntArray): Bitmap {
        val size = 128
        val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        // Gradient circle background
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 0f, size.toFloat(), size.toFloat(),
                gradientColors, null, Shader.TileMode.CLAMP
            )
        }
        canvas.drawCircle(size / 2f, size / 2f, size / 2f, bgPaint)

        // Emoji text
        val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = size * 0.5f
            textAlign = Paint.Align.CENTER
        }
        val textY = size / 2f - (textPaint.descent() + textPaint.ascent()) / 2f
        canvas.drawText(emoji, size / 2f, textY, textPaint)

        return bitmap
    }

    private fun createGradientBanner(emoji: String, title: String, subtitle: String, gradientColors: IntArray): Bitmap {
        val width = 1024
        val height = 256
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        // Gradient background
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 0f, width.toFloat(), 0f,
                gradientColors, null, Shader.TileMode.CLAMP
            )
        }
        canvas.drawRoundRect(RectF(0f, 0f, width.toFloat(), height.toFloat()), 24f, 24f, bgPaint)

        // Decorative circles
        val circlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            alpha = 20
        }
        canvas.drawCircle(width * 0.85f, height * 0.2f, 120f, circlePaint)
        canvas.drawCircle(width * 0.9f, height * 0.8f, 80f, circlePaint)

        // Large emoji
        val emojiPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = height * 0.45f
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText(emoji, width * 0.15f, height * 0.65f, emojiPaint)

        // Title text
        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = height * 0.18f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.LEFT
        }
        canvas.drawText(title, width * 0.3f, height * 0.45f, titlePaint)

        // Subtitle
        val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            alpha = 200
            textSize = height * 0.12f
            textAlign = Paint.Align.LEFT
        }
        canvas.drawText(subtitle.take(48), width * 0.3f, height * 0.7f, subPaint)

        return bitmap
    }

    private fun registerTokenWithServer(token: String) {
        serviceScope.launch {
            try {
                apiService.registerFcmToken(
                    RegisterFcmTokenRequest(
                        token = token,
                        deviceName = "${Build.MANUFACTURER} ${Build.MODEL}",
                        platform = "android"
                    )
                )
                getSharedPreferences("fcm_prefs", MODE_PRIVATE)
                    .edit()
                    .putBoolean("token_needs_sync", false)
                    .apply()
                Timber.d("FCM token registered with server")
            } catch (e: Exception) {
                Timber.e(e, "Failed to register FCM token with server")
            }
        }
    }
}
