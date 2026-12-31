package com.example.core.telecom

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R

object CallbackReminderScheduler {
    private const val CHANNEL_ID = "auradial_callback_reminders"
    const val EXTRA_NAME = "extra_reminder_name"
    const val EXTRA_NUMBER = "extra_reminder_number"

    fun computeRequestCode(number: String, delayMinutes: Int): Int {
        val safeDelay = delayMinutes.coerceAtLeast(1)
        val combined = "$number#$safeDelay".hashCode()
        return combined and 0x7FFFFFFF
    }

    fun hasNotificationPermission(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return true
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.POST_NOTIFICATIONS
        ) == PackageManager.PERMISSION_GRANTED
    }

    fun schedule(context: Context, displayName: String, number: String, delayMinutes: Int): Boolean {
        if (number.isBlank()) return false
        val safeDelay = delayMinutes.coerceAtLeast(1)
        val alarmManager = context.getSystemService(AlarmManager::class.java) ?: return false
        val triggerAtMillis = System.currentTimeMillis() + safeDelay * 60_000L
        val intent = Intent(context, CallbackReminderReceiver::class.java).apply {
            putExtra(EXTRA_NAME, displayName)
            putExtra(EXTRA_NUMBER, number)
        }
        val reqCode = computeRequestCode(number, safeDelay)
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            reqCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        return runCatching {
            alarmManager.set(AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent)
            true
        }.getOrDefault(false)
    }

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(NotificationManager::class.java)
            val channel = NotificationChannel(
                CHANNEL_ID,
                context.getString(R.string.reminder_channel_name),
                NotificationManager.IMPORTANCE_HIGH
            )
            manager?.createNotificationChannel(channel)
        }
    }

    fun showNotification(context: Context, displayName: String, number: String) {
        if (!hasNotificationPermission(context)) return
        ensureChannel(context)
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        val tapIntent = Intent(context, MainActivity::class.java).apply {
            action = Intent.ACTION_DIAL
            data = android.net.Uri.fromParts("tel", number, null)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        val notifId = number.hashCode() and 0x7FFFFFFF
        val pendingIntent = PendingIntent.getActivity(
            context,
            notifId,
            tapIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.sym_action_call)
            .setContentTitle(context.getString(R.string.reminder_notif_title, displayName))
            .setContentText(number)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setContentIntent(pendingIntent)
            .build()
        runCatching {
            manager.notify(notifId, notification)
        }
    }
}

class CallbackReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val name = intent.getStringExtra(CallbackReminderScheduler.EXTRA_NAME).orEmpty()
        val number = intent.getStringExtra(CallbackReminderScheduler.EXTRA_NUMBER).orEmpty()
        if (number.isNotBlank()) {
            CallbackReminderScheduler.showNotification(context, name.ifBlank { number }, number)
        }
    }
}
