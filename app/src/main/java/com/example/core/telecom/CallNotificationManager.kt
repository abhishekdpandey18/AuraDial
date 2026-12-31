package com.example.core.telecom

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Person
import android.content.Context
import android.content.Intent
import android.os.Build
import android.telecom.Call
import androidx.core.app.NotificationCompat
import com.example.R
import com.example.feature.incall.InCallActivity

class CallNotificationManager(private val context: Context) {

    private val notificationManager = context.getSystemService(NotificationManager::class.java)

    fun ensureChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                context.getString(R.string.incall_notification_channel),
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = context.getString(R.string.incall_notification_channel_desc)
                setSound(null, null)
                lockscreenVisibility = Notification.VISIBILITY_PUBLIC
            }
            notificationManager?.createNotificationChannel(channel)
        }
    }

    fun buildCallNotification(state: ActiveCallUiState): Notification {
        ensureChannel()
        val fullScreenIntent = Intent(context, InCallActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        val contentPending = PendingIntent.getActivity(
            context,
            REQ_CONTENT,
            fullScreenIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val hangupIntent = Intent(context, OneDialInCallService::class.java).apply {
            action = ACTION_END_CALL
        }
        val hangupPending = PendingIntent.getService(
            context,
            REQ_END,
            hangupIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val title = state.displayName.ifBlank { state.number.ifBlank { context.getString(R.string.recents_unknown_caller) } }
        val isRinging = state.state == Call.STATE_RINGING

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val caller = Person.Builder()
                .setName(title)
                .setImportant(true)
                .build()

            val style = if (isRinging) {
                val answerIntent = Intent(context, OneDialInCallService::class.java).apply {
                    action = ACTION_ANSWER_CALL
                }
                val answerPending = PendingIntent.getService(
                    context,
                    REQ_ANSWER,
                    answerIntent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
                Notification.CallStyle.forIncomingCall(caller, hangupPending, answerPending)
            } else {
                Notification.CallStyle.forOngoingCall(caller, hangupPending)
            }

            return Notification.Builder(context, CHANNEL_ID)
                .setSmallIcon(android.R.drawable.sym_action_call)
                .setContentIntent(contentPending)
                .apply {
                    if (isRinging) {
                        setFullScreenIntent(contentPending, true)
                    }
                }
                .setStyle(style)
                .setOngoing(true)
                .setAutoCancel(false)
                .setCategory(Notification.CATEGORY_CALL)
                .build()
        }

        return NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.sym_action_call)
            .setContentTitle(title)
            .setContentText(
                context.getString(
                    if (isRinging) R.string.incall_notification_incoming else R.string.incall_notification_ongoing
                )
            )
            .setContentIntent(contentPending)
            .apply {
                if (isRinging) {
                    setFullScreenIntent(contentPending, true)
                }
            }
            .setOngoing(true)
            .setAutoCancel(false)
            .setCategory(NotificationCompat.CATEGORY_CALL)
            .addAction(0, context.getString(R.string.incall_end), hangupPending)
            .build()
    }

    fun cancel() {
        notificationManager?.cancel(NOTIFICATION_ID)
    }

    companion object {
        const val CHANNEL_ID = "auradial_active_calls"
        const val NOTIFICATION_ID = 4102
        const val ACTION_ANSWER_CALL = "com.example.ACTION_ANSWER_CALL"
        const val ACTION_END_CALL = "com.example.ACTION_END_CALL"
        private const val REQ_CONTENT = 100
        private const val REQ_ANSWER = 101
        private const val REQ_END = 102
    }
}
