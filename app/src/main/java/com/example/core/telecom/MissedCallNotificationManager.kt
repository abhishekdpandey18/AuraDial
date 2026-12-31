package com.example.core.telecom

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.net.Uri
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.core.domain.DialerCustomizationState
import com.example.core.domain.MissedNotificationAction
import com.example.core.domain.MissedNotificationPreset
import com.example.core.domain.NotificationAccentMode
import com.example.core.domain.NotificationAvatarShape
import com.example.core.domain.NotificationLockPrivacy
import com.example.core.domain.NotificationVibrationPattern
import com.example.core.domain.PhoneNumberNormalizer
import com.example.core.domain.parseHexColorLong
import java.util.concurrent.ConcurrentHashMap

data class MissedNotifPresetConfig(
    val isStealth: Boolean,
    val colorize: Boolean,
    val highPriority: Boolean,
    val defaultAvatarShape: NotificationAvatarShape,
    val defaultAccentMode: NotificationAccentMode,
    val defaultShowNumber: Boolean,
    val defaultShowTime: Boolean,
    val defaultShowCountBadge: Boolean,
    val defaultVibration: NotificationVibrationPattern,
    val defaultActions: List<MissedNotificationAction>,
    val surfaceArgb: Long,
    val borderArgb: Long
)

class MissedCallNotificationManager(private val context: Context) {

    private val notificationManager: NotificationManager? =
        context.getSystemService(NotificationManager::class.java)
    private val missedCounts = ConcurrentHashMap<String, Int>()
    private val notifIdToNormalized = ConcurrentHashMap<Int, String>()

    fun ensureChannels() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val nm = notificationManager ?: return
        val desc = context.getString(R.string.missed_notif_channel_desc)

        val defs = listOf(
            Triple(CHANNEL_DEFAULT, R.string.missed_notif_channel_default, NotificationManager.IMPORTANCE_HIGH),
            Triple(CHANNEL_DOUBLE, R.string.missed_notif_channel_double, NotificationManager.IMPORTANCE_HIGH),
            Triple(CHANNEL_SHORT, R.string.missed_notif_channel_short, NotificationManager.IMPORTANCE_DEFAULT),
            Triple(CHANNEL_SILENT, R.string.missed_notif_channel_silent, NotificationManager.IMPORTANCE_LOW)
        )
        defs.forEach { (id, nameRes, importance) ->
            val channel = NotificationChannel(id, context.getString(nameRes), importance).apply {
                description = desc
                lockscreenVisibility = Notification.VISIBILITY_PRIVATE
                when (id) {
                    CHANNEL_DEFAULT -> {
                        enableVibration(true)
                        vibrationPattern = longArrayOf(0, 220, 140, 220)
                    }
                    CHANNEL_DOUBLE -> {
                        enableVibration(true)
                        vibrationPattern = longArrayOf(0, 180, 100, 180, 100, 180)
                    }
                    CHANNEL_SHORT -> {
                        enableVibration(true)
                        vibrationPattern = longArrayOf(0, 90)
                    }
                    CHANNEL_SILENT -> {
                        enableVibration(false)
                        setSound(null, null)
                    }
                }
            }
            nm.createNotificationChannel(channel)
        }
    }

    fun showMissedCall(
        event: MissedCallEvent,
        customization: DialerCustomizationState,
        isTestPreview: Boolean = false
    ) {
        if (!hasNotificationPermission()) return
        ensureChannels()
        val nm = notificationManager ?: return

        val normalized = PhoneNumberNormalizer.normalize(event.rawNumber)
            .ifBlank { event.rawNumber.ifBlank { "unknown" } }
        val count = if (isTestPreview) 2 else {
            missedCounts.merge(normalized, 1) { old, inc -> old + inc } ?: 1
        }

        val presetCfg = resolvePresetConfig(customization.missedNotifPreset)
        val isStealth = presetCfg.isStealth
        val effectiveLockPrivacy = if (isStealth) {
            NotificationLockPrivacy.HIDE_CONTENT
        } else {
            customization.missedNotifLockPrivacy
        }
        val effectiveVibe = if (customization.missedNotifVibration == NotificationVibrationPattern.DEFAULT) {
            presetCfg.defaultVibration
        } else {
            customization.missedNotifVibration
        }
        val channelId = channelIdFor(effectiveVibe)

        val accentColorInt = resolveAccentArgb(
            mode = customization.missedNotifAccent,
            appAccentHex = customization.accentHex
        ).toInt()

        val displayName = event.displayName.ifBlank {
            event.rawNumber.ifBlank { context.getString(R.string.recents_unknown_caller) }
        }
        val formattedNumber = PhoneNumberNormalizer.formatForDisplay(event.rawNumber)

        val title = when {
            isStealth -> context.getString(R.string.missed_notif_stealth_title)
            count > 1 && customization.missedNotifShowCountBadge -> {
                context.getString(R.string.missed_notif_title_multi, count)
            }
            else -> context.getString(R.string.missed_notif_title_single)
        }

        val body = when {
            isStealth -> context.getString(R.string.missed_notif_stealth_body)
            customization.missedNotifShowNumber && formattedNumber.isNotBlank() && formattedNumber != displayName -> {
                "$displayName • $formattedNumber"
            }
            else -> displayName
        }

        val openRecentsIntent = Intent(context, MainActivity::class.java).apply {
            action = MainActivity.ACTION_OPEN_MISSED
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        val contentPending = PendingIntent.getActivity(
            context,
            (normalized.hashCode() and 0x7FFF) + 1000,
            openRecentsIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val builder = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(android.R.drawable.sym_call_missed)
            .setContentTitle(title)
            .setContentText(body)
            .setColor(accentColorInt)
            .setColorized(presetCfg.colorize && !isStealth)
            .setWhen(event.timestampMillis)
            .setShowWhen(customization.missedNotifShowTime && !isStealth)
            .setNumber(if (customization.missedNotifShowCountBadge && !isStealth) count else 0)
            .setAutoCancel(true)
            .setContentIntent(contentPending)
            .setCategory(NotificationCompat.CATEGORY_MISSED_CALL)
            .setPriority(
                if (presetCfg.highPriority) NotificationCompat.PRIORITY_HIGH else NotificationCompat.PRIORITY_DEFAULT
            )
            .setVisibility(
                when (effectiveLockPrivacy) {
                    NotificationLockPrivacy.SHOW_ALL -> NotificationCompat.VISIBILITY_PUBLIC
                    NotificationLockPrivacy.NAME_ONLY -> NotificationCompat.VISIBILITY_PRIVATE
                    NotificationLockPrivacy.HIDE_CONTENT -> NotificationCompat.VISIBILITY_SECRET
                }
            )

        if (effectiveLockPrivacy != NotificationLockPrivacy.SHOW_ALL || isStealth) {
            val publicVersion = NotificationCompat.Builder(context, channelId)
                .setSmallIcon(android.R.drawable.sym_call_missed)
                .setContentTitle(context.getString(R.string.missed_notif_stealth_title))
                .setContentText(
                    if (effectiveLockPrivacy == NotificationLockPrivacy.NAME_ONLY && !isStealth) {
                        displayName
                    } else {
                        context.getString(R.string.missed_notif_stealth_body)
                    }
                )
                .setColor(accentColorInt)
                .setShowWhen(customization.missedNotifShowTime && !isStealth)
                .build()
            builder.setPublicVersion(publicVersion)
        }

        if (!isStealth && customization.missedNotifAvatarShape != NotificationAvatarShape.HIDDEN) {
            val initials = displayName
                .split(" ")
                .filter { it.isNotBlank() }
                .take(2)
                .joinToString("") { it.first().uppercaseChar().toString() }
                .ifBlank { "?" }
            val avatar = createAvatarBitmap(
                initials = initials,
                bgColorInt = accentColorInt,
                squircle = customization.missedNotifAvatarShape == NotificationAvatarShape.SQUIRCLE
            )
            builder.setLargeIcon(avatar)
        }

        if (!isStealth) {
            val actionsToAttach = customization.missedNotifActions
                .ifEmpty { presetCfg.defaultActions }
                .take(3)
            val reqBase = (normalized.hashCode() and 0x7FFF) * 10
            actionsToAttach.forEachIndexed { idx, action ->
                val actionIntent = Intent(context, MissedCallActionReceiver::class.java).apply {
                    this.action = when (action) {
                        MissedNotificationAction.CALL_BACK -> MissedCallActionReceiver.ACTION_CALL_BACK
                        MissedNotificationAction.MESSAGE -> MissedCallActionReceiver.ACTION_MESSAGE
                        MissedNotificationAction.WHATSAPP -> MissedCallActionReceiver.ACTION_WHATSAPP
                        MissedNotificationAction.REMIND_15M -> MissedCallActionReceiver.ACTION_REMIND_15M
                    }
                    putExtra(MissedCallActionReceiver.EXTRA_NUMBER, event.rawNumber)
                    putExtra(MissedCallActionReceiver.EXTRA_NAME, displayName)
                    putExtra(MissedCallActionReceiver.EXTRA_NOTIF_ID, notifIdFor(normalized, isTestPreview))
                }
                val actionPending = PendingIntent.getBroadcast(
                    context,
                    reqBase + idx + 2000,
                    actionIntent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
                val labelRes = when (action) {
                    MissedNotificationAction.CALL_BACK -> R.string.missed_notif_action_callback
                    MissedNotificationAction.MESSAGE -> R.string.missed_notif_action_message
                    MissedNotificationAction.WHATSAPP -> R.string.missed_notif_action_whatsapp
                    MissedNotificationAction.REMIND_15M -> R.string.missed_notif_action_remind
                }
                val iconRes = when (action) {
                    MissedNotificationAction.CALL_BACK -> android.R.drawable.sym_action_call
                    MissedNotificationAction.MESSAGE -> android.R.drawable.sym_action_chat
                    MissedNotificationAction.WHATSAPP -> android.R.drawable.sym_action_email
                    MissedNotificationAction.REMIND_15M -> android.R.drawable.ic_lock_idle_alarm
                }
                builder.addAction(iconRes, context.getString(labelRes), actionPending)
            }
        }

        if (customization.missedNotifGroupMultiple && !isStealth && !isTestPreview) {
            builder.setGroup(GROUP_KEY_MISSED)
            val totalMissed = missedCounts.values.sum()
            if (totalMissed > 1) {
                val summary = NotificationCompat.Builder(context, channelId)
                    .setSmallIcon(android.R.drawable.sym_call_missed)
                    .setContentTitle(context.getString(R.string.missed_notif_group_summary, totalMissed))
                    .setColor(accentColorInt)
                    .setGroup(GROUP_KEY_MISSED)
                    .setGroupSummary(true)
                    .setAutoCancel(true)
                    .setContentIntent(contentPending)
                    .build()
                runCatching { nm.notify(SUMMARY_NOTIFICATION_ID, summary) }
            }
        }

        val targetNotifId = notifIdFor(normalized, isTestPreview)
        if (!isTestPreview) {
            notifIdToNormalized[targetNotifId] = normalized
        }
        runCatching { nm.notify(targetNotifId, builder.build()) }
    }

    fun showTestPreview(customization: DialerCustomizationState) {
        val sampleEvent = MissedCallEvent(
            rawNumber = context.getString(R.string.missed_notif_preview_number),
            displayName = context.getString(R.string.missed_notif_preview_caller),
            timestampMillis = System.currentTimeMillis() - 120_000L
        )
        showMissedCall(sampleEvent, customization, isTestPreview = true)
    }

    fun cancelAll() {
        missedCounts.clear()
        notifIdToNormalized.clear()
        val nm = notificationManager ?: return
        runCatching {
            nm.cancel(SUMMARY_NOTIFICATION_ID)
            nm.cancel(TEST_PREVIEW_NOTIFICATION_ID)
            nm.activeNotifications
                .filter { it.id in MISSED_ID_RANGE_START..MISSED_ID_RANGE_END }
                .forEach { nm.cancel(it.id) }
        }
    }

    fun cancelById(notificationId: Int) {
        val removedKey = notifIdToNormalized.remove(notificationId)
        if (removedKey != null) {
            missedCounts.remove(removedKey)
        }
        runCatching { notificationManager?.cancel(notificationId) }
    }

    fun getTrackedCount(rawNumber: String): Int {
        val normalized = PhoneNumberNormalizer.normalize(rawNumber)
            .ifBlank { rawNumber.ifBlank { "unknown" } }
        return missedCounts[normalized] ?: 0
    }

    private fun hasNotificationPermission(): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return true
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.POST_NOTIFICATIONS
        ) == PackageManager.PERMISSION_GRANTED
    }

    private fun notifIdFor(normalized: String, isTestPreview: Boolean): Int {
        if (isTestPreview) return TEST_PREVIEW_NOTIFICATION_ID
        val offset = (normalized.hashCode() and 0x7FFF) % 500
        return MISSED_ID_RANGE_START + offset
    }

    private fun channelIdFor(pattern: NotificationVibrationPattern): String = when (pattern) {
        NotificationVibrationPattern.DEFAULT -> CHANNEL_DEFAULT
        NotificationVibrationPattern.DOUBLE -> CHANNEL_DOUBLE
        NotificationVibrationPattern.SHORT -> CHANNEL_SHORT
        NotificationVibrationPattern.SILENT -> CHANNEL_SILENT
    }

    private fun createAvatarBitmap(initials: String, bgColorInt: Int, squircle: Boolean): Bitmap {
        val sizePx = (context.resources.displayMetrics.density * 48f).toInt().coerceIn(72, 192)
        val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = bgColorInt }
        val rect = RectF(0f, 0f, sizePx.toFloat(), sizePx.toFloat())
        if (squircle) {
            val radius = sizePx * 0.28f
            canvas.drawRoundRect(rect, radius, radius, bgPaint)
        } else {
            canvas.drawOval(rect, bgPaint)
        }
        val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.WHITE
            textAlign = Paint.Align.CENTER
            textSize = sizePx * 0.38f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val baseline = (sizePx / 2f) - ((textPaint.descent() + textPaint.ascent()) / 2f)
        canvas.drawText(initials, sizePx / 2f, baseline, textPaint)
        return bitmap
    }

    companion object {
        const val CHANNEL_DEFAULT = "auradial_missed_default"
        const val CHANNEL_DOUBLE = "auradial_missed_double"
        const val CHANNEL_SHORT = "auradial_missed_short"
        const val CHANNEL_SILENT = "auradial_missed_silent"
        private const val GROUP_KEY_MISSED = "com.auradial.GROUP_MISSED_CALLS"
        private const val SUMMARY_NOTIFICATION_ID = 5000
        private const val TEST_PREVIEW_NOTIFICATION_ID = 5001
        private const val MISSED_ID_RANGE_START = 5100
        private const val MISSED_ID_RANGE_END = 5600

        fun resolveAccentArgb(mode: NotificationAccentMode, appAccentHex: String): Long = when (mode) {
            NotificationAccentMode.RED -> 0xFFE53935L
            NotificationAccentMode.APP_ACCENT -> parseHexColorLong(appAccentHex, 0xFF00B755L)
            NotificationAccentMode.MONOCHROME -> 0xFF78909CL
        }

        fun resolvePresetConfig(preset: MissedNotificationPreset): MissedNotifPresetConfig = when (preset) {
            MissedNotificationPreset.ONE_UI_CLASSIC -> MissedNotifPresetConfig(
                isStealth = false,
                colorize = false,
                highPriority = true,
                defaultAvatarShape = NotificationAvatarShape.CIRCLE,
                defaultAccentMode = NotificationAccentMode.RED,
                defaultShowNumber = true,
                defaultShowTime = true,
                defaultShowCountBadge = true,
                defaultVibration = NotificationVibrationPattern.DEFAULT,
                defaultActions = listOf(MissedNotificationAction.CALL_BACK, MissedNotificationAction.MESSAGE),
                surfaceArgb = 0xFF1E222BL,
                borderArgb = 0x33FFFFFFL
            )
            MissedNotificationPreset.ONE_UI_DARK_PILL -> MissedNotifPresetConfig(
                isStealth = false,
                colorize = false,
                highPriority = true,
                defaultAvatarShape = NotificationAvatarShape.SQUIRCLE,
                defaultAccentMode = NotificationAccentMode.APP_ACCENT,
                defaultShowNumber = true,
                defaultShowTime = true,
                defaultShowCountBadge = true,
                defaultVibration = NotificationVibrationPattern.SHORT,
                defaultActions = listOf(
                    MissedNotificationAction.CALL_BACK,
                    MissedNotificationAction.MESSAGE,
                    MissedNotificationAction.REMIND_15M
                ),
                surfaceArgb = 0xFF141820L,
                borderArgb = 0x44FFFFFFL
            )
            MissedNotificationPreset.AMOLED_MINIMAL -> MissedNotifPresetConfig(
                isStealth = false,
                colorize = false,
                highPriority = false,
                defaultAvatarShape = NotificationAvatarShape.HIDDEN,
                defaultAccentMode = NotificationAccentMode.MONOCHROME,
                defaultShowNumber = false,
                defaultShowTime = true,
                defaultShowCountBadge = true,
                defaultVibration = NotificationVibrationPattern.SHORT,
                defaultActions = listOf(MissedNotificationAction.CALL_BACK),
                surfaceArgb = 0xFF000000L,
                borderArgb = 0x29FFFFFFL
            )
            MissedNotificationPreset.ACCENT_GLOW -> MissedNotifPresetConfig(
                isStealth = false,
                colorize = true,
                highPriority = true,
                defaultAvatarShape = NotificationAvatarShape.CIRCLE,
                defaultAccentMode = NotificationAccentMode.APP_ACCENT,
                defaultShowNumber = true,
                defaultShowTime = true,
                defaultShowCountBadge = true,
                defaultVibration = NotificationVibrationPattern.DEFAULT,
                defaultActions = listOf(MissedNotificationAction.CALL_BACK, MissedNotificationAction.WHATSAPP),
                surfaceArgb = 0xFF162520L,
                borderArgb = 0x6600B755L
            )
            MissedNotificationPreset.COMPACT_ACTION_BAR -> MissedNotifPresetConfig(
                isStealth = false,
                colorize = false,
                highPriority = true,
                defaultAvatarShape = NotificationAvatarShape.SQUIRCLE,
                defaultAccentMode = NotificationAccentMode.RED,
                defaultShowNumber = false,
                defaultShowTime = true,
                defaultShowCountBadge = true,
                defaultVibration = NotificationVibrationPattern.SHORT,
                defaultActions = listOf(
                    MissedNotificationAction.CALL_BACK,
                    MissedNotificationAction.MESSAGE,
                    MissedNotificationAction.WHATSAPP
                ),
                surfaceArgb = 0xFF1B1F27L,
                borderArgb = 0x33FFFFFFL
            )
            MissedNotificationPreset.VIP_PRIORITY_CARD -> MissedNotifPresetConfig(
                isStealth = false,
                colorize = true,
                highPriority = true,
                defaultAvatarShape = NotificationAvatarShape.CIRCLE,
                defaultAccentMode = NotificationAccentMode.RED,
                defaultShowNumber = true,
                defaultShowTime = true,
                defaultShowCountBadge = true,
                defaultVibration = NotificationVibrationPattern.DOUBLE,
                defaultActions = listOf(
                    MissedNotificationAction.CALL_BACK,
                    MissedNotificationAction.MESSAGE,
                    MissedNotificationAction.REMIND_15M
                ),
                surfaceArgb = 0xFF28191BL,
                borderArgb = 0x66E53935L
            )
            MissedNotificationPreset.STEALTH_PRIVACY -> MissedNotifPresetConfig(
                isStealth = true,
                colorize = false,
                highPriority = false,
                defaultAvatarShape = NotificationAvatarShape.HIDDEN,
                defaultAccentMode = NotificationAccentMode.MONOCHROME,
                defaultShowNumber = false,
                defaultShowTime = false,
                defaultShowCountBadge = false,
                defaultVibration = NotificationVibrationPattern.SILENT,
                defaultActions = emptyList(),
                surfaceArgb = 0xFF121318L,
                borderArgb = 0x22FFFFFFL
            )
        }
    }
}

class MissedCallActionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val number = intent.getStringExtra(EXTRA_NUMBER).orEmpty()
        val name = intent.getStringExtra(EXTRA_NAME).orEmpty().ifBlank { number }
        val notifId = intent.getIntExtra(EXTRA_NOTIF_ID, -1)
        if (notifId > 0) {
            val app = context.applicationContext as? com.example.OneDialApp
            if (app != null) {
                app.container.missedCallNotificationManager.cancelById(notifId)
            } else {
                context.getSystemService(NotificationManager::class.java)?.cancel(notifId)
            }
        }
        if (number.isBlank()) return

        when (intent.action) {
            ACTION_CALL_BACK -> {
                val safe = sanitizeDialTarget(number) ?: return
                val dialIntent = Intent(Intent.ACTION_DIAL, Uri.fromParts("tel", safe, null)).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                runCatching { context.startActivity(dialIntent) }
            }
            ACTION_MESSAGE -> {
                val safe = sanitizeDialTarget(number) ?: return
                val smsIntent = Intent(Intent.ACTION_SENDTO, Uri.fromParts("smsto", safe, null)).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                runCatching { context.startActivity(smsIntent) }
            }
            ACTION_WHATSAPP -> {
                val digits = sanitizeWhatsAppDigits(number) ?: return
                val waIntent = Intent(Intent.ACTION_VIEW, Uri.parse("https://wa.me/$digits")).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                runCatching { context.startActivity(waIntent) }
            }
            ACTION_REMIND_15M -> {
                CallbackReminderScheduler.schedule(
                    context = context,
                    displayName = name,
                    number = number,
                    delayMinutes = 15
                )
            }
        }
    }

    companion object {
        const val ACTION_CALL_BACK = "com.example.MISSED_ACTION_CALL_BACK"
        const val ACTION_MESSAGE = "com.example.MISSED_ACTION_MESSAGE"
        const val ACTION_WHATSAPP = "com.example.MISSED_ACTION_WHATSAPP"
        const val ACTION_REMIND_15M = "com.example.MISSED_ACTION_REMIND_15M"
        const val EXTRA_NUMBER = "extra_missed_number"
        const val EXTRA_NAME = "extra_missed_name"
        const val EXTRA_NOTIF_ID = "extra_missed_notif_id"

        fun sanitizeDialTarget(rawNumber: String): String? =
            PhoneNumberNormalizer.sanitizeForDialpad(rawNumber).takeIf { it.isNotEmpty() }

        fun sanitizeWhatsAppDigits(rawNumber: String): String? {
            if (rawNumber.contains('*') || rawNumber.contains('#')) return null
            return PhoneNumberNormalizer.normalizeForWhatsApp(rawNumber).takeIf { it.isNotEmpty() }
        }
    }
}
