package com.example.notifications

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.app.Person
import androidx.core.app.RemoteInput
import com.example.MainActivity
import com.example.R
import com.example.data.local.ActiveChatScreenState
import com.example.data.local.AlarmToneMode
import com.example.data.local.FamilyNotificationTracker
import com.example.data.local.UserAppPreferences

object FamilyChatNotificationManager {

    private const val COUPLE_CHAT_NOTIF_ID = 41001
    private const val MISS_YOU_NOTIF_ID = 41002

    fun resolveTargetRoute(moduleKey: String?): String {
        return when (moduleKey?.lowercase()) {
            "couple_chat", "miss_you", "date_invite" -> "couple_chat"
            "love_corner" -> "love_corner"
            "time_capsule" -> "time_capsule"
            "baby_journal" -> "baby_journal"
            else -> "couple_chat"
        }
    }

    fun isCategoryEnabled(prefs: UserAppPreferences, moduleKey: String?, messageType: String? = null): Boolean {
        val key = moduleKey?.lowercase().orEmpty()
        return when {
            key == "miss_you" || messageType == "DATE_INVITE" || key == "date_invite" ->
                prefs.notifMissYouAndDateEnabled
            key == "couple_chat" ->
                prefs.notifCoupleChatEnabled
            key == "love_corner" || key == "time_capsule" ->
                prefs.notifLoveAndCapsuleEnabled
            key == "baby_journal" ->
                prefs.notifAlshamiraUpdatesEnabled
            else -> true
        }
    }

    fun showCoupleChatMessageNotification(
        context: Context,
        senderName: String,
        body: String,
        timestampMillis: Long = System.currentTimeMillis(),
        isMissYou: Boolean = false
    ) {
        if (!FamilyAlarmManager.hasNotificationPermission(context)) return
        if (ActiveChatScreenState.isViewingCoupleChat()) return
        FamilyAlarmManager.ensureNotificationChannels(context)

        val tracker = FamilyNotificationTracker(context)
        val recentLines = if (isMissYou) {
            emptyList()
        } else {
            tracker.appendAndGetRecentChatLines(
                senderName = senderName.ifBlank { "Pasangan" },
                text = body,
                timestampMillis = timestampMillis
            )
        }

        val targetIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra(FamilyAlarmManager.EXTRA_TARGET_ROUTE, "couple_chat")
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            if (isMissYou) MISS_YOU_NOTIF_ID else COUPLE_CHAT_NOTIF_ID,
            targetIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val selfPerson = Person.Builder()
            .setName("Anda")
            .build()

        val builder = NotificationCompat.Builder(context, FamilyAlarmManager.CHANNEL_COUPLE_CHAT)
            .setSmallIcon(R.mipmap.ic_launcher_round)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(if (isMissYou) NotificationCompat.CATEGORY_SOCIAL else NotificationCompat.CATEGORY_MESSAGE)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setSound(FamilyAlarmManager.resolveToneUri(AlarmToneMode.GENTLE_CHIME))
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)

        if (isMissYou || recentLines.isEmpty()) {
            val title = if (isMissYou) "$senderName mengirim sinyal rindu 💕" else senderName
            builder
                .setContentTitle(title)
                .setContentText(body)
                .setStyle(NotificationCompat.BigTextStyle().bigText(body))
        } else {
            val messagingStyle = NotificationCompat.MessagingStyle(selfPerson)
                .setConversationTitle("Chat Berdua • Our Little Home")
                .setGroupConversation(false)
            recentLines.forEach { line ->
                val person = Person.Builder().setName(line.senderName).build()
                messagingStyle.addMessage(line.text, line.timestampMillis, person)
            }
            val latest = recentLines.last()
            val summaryTitle = if (recentLines.size > 1) {
                "${latest.senderName} (${recentLines.size} pesan)"
            } else {
                latest.senderName
            }
            builder
                .setContentTitle(summaryTitle)
                .setContentText(latest.text)
                .setNumber(recentLines.size)
                .setStyle(messagingStyle)
        }

        if (isMissYou) {
            triggerMissYouHeartbeat(context)
        } else {
            builder.addAction(buildDirectReplyAction(context))
        }

        try {
            NotificationManagerCompat.from(context).notify(
                if (isMissYou) MISS_YOU_NOTIF_ID else COUPLE_CHAT_NOTIF_ID,
                builder.build()
            )
        } catch (_: SecurityException) {
            // Permission revoked at runtime
        }
    }

    fun showCoupleChatRepliedUpdate(context: Context, replyText: String) {
        if (!FamilyAlarmManager.hasNotificationPermission(context)) return
        FamilyAlarmManager.ensureNotificationChannels(context)

        val targetIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra(FamilyAlarmManager.EXTRA_TARGET_ROUTE, "couple_chat")
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            COUPLE_CHAT_NOTIF_ID,
            targetIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val selfPerson = Person.Builder().setName("Anda").build()
        val recentLines = FamilyNotificationTracker(context).getRecentChatLines()
            .ifEmpty { listOf(com.example.data.local.CachedChatNotifLine("Anda", replyText, System.currentTimeMillis())) }

        val messagingStyle = NotificationCompat.MessagingStyle(selfPerson)
            .setConversationTitle("Chat Berdua • Our Little Home")
            .setGroupConversation(false)
        recentLines.forEach { line ->
            val person = if (line.senderName == "Anda") selfPerson
            else Person.Builder().setName(line.senderName).build()
            messagingStyle.addMessage(line.text, line.timestampMillis, person)
        }

        val notification = NotificationCompat.Builder(context, FamilyAlarmManager.CHANNEL_COUPLE_CHAT)
            .setSmallIcon(R.mipmap.ic_launcher_round)
            .setContentTitle("Balasan terkirim ke Pasangan")
            .setContentText("Anda: $replyText")
            .setStyle(messagingStyle)
            .setOnlyAlertOnce(true)
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .addAction(buildDirectReplyAction(context))
            .build()

        try {
            NotificationManagerCompat.from(context).notify(COUPLE_CHAT_NOTIF_ID, notification)
        } catch (_: SecurityException) {
            // Permission revoked at runtime
        }
    }

    private fun buildDirectReplyAction(context: Context): NotificationCompat.Action {
        val remoteInput = RemoteInput.Builder(FamilyChatReplyReceiver.KEY_TEXT_REPLY)
            .setLabel(context.getString(R.string.notif_action_reply))
            .build()
        val replyIntent = Intent(context, FamilyChatReplyReceiver::class.java).apply {
            action = FamilyChatReplyReceiver.ACTION_REPLY_COUPLE_CHAT
        }
        val mutableFlag = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            PendingIntent.FLAG_MUTABLE
        } else {
            0
        }
        val replyPendingIntent = PendingIntent.getBroadcast(
            context,
            COUPLE_CHAT_NOTIF_ID + 50,
            replyIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or mutableFlag
        )
        return NotificationCompat.Action.Builder(
            android.R.drawable.ic_menu_send,
            context.getString(R.string.notif_action_reply),
            replyPendingIntent
        )
            .addRemoteInput(remoteInput)
            .setAllowGeneratedReplies(true)
            .build()
    }

    fun showFamilyEventNotification(
        context: Context,
        eventKey: String,
        moduleKey: String,
        title: String,
        body: String
    ) {
        if (!FamilyAlarmManager.hasNotificationPermission(context)) return
        val targetRoute = resolveTargetRoute(moduleKey)
        if (ActiveChatScreenState.isViewingRoute(targetRoute)) return
        FamilyAlarmManager.ensureNotificationChannels(context)

        val channelId = when (moduleKey.lowercase()) {
            "couple_chat", "miss_you", "date_invite" -> FamilyAlarmManager.CHANNEL_COUPLE_CHAT
            "love_corner", "time_capsule" -> FamilyAlarmManager.CHANNEL_LOVE_CAPSULE
            "baby_journal" -> FamilyAlarmManager.CHANNEL_ALSHAMIRA_UPDATES
            else -> FamilyAlarmManager.CHANNEL_COUPLE_CHAT
        }

        val notifId = 42000 + (eventKey.hashCode() and 0x0FFF)
        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra(FamilyAlarmManager.EXTRA_TARGET_ROUTE, targetRoute)
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            notifId,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.mipmap.ic_launcher_round)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_SOCIAL)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setSound(FamilyAlarmManager.resolveToneUri(AlarmToneMode.GENTLE_CHIME))
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .build()

        try {
            NotificationManagerCompat.from(context).notify(notifId, notification)
        } catch (_: SecurityException) {
            // Ignored when permission revoked
        }
    }

    fun clearChatNotifications(context: Context) {
        FamilyNotificationTracker(context).clearRecentChatLines()
        val manager = NotificationManagerCompat.from(context)
        manager.cancel(COUPLE_CHAT_NOTIF_ID)
        manager.cancel(MISS_YOU_NOTIF_ID)
    }

    @Suppress("DEPRECATION")
    private fun triggerMissYouHeartbeat(context: Context) {
        try {
            val pattern = longArrayOf(0L, 120L, 90L, 260L)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val vm = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
                vm?.defaultVibrator?.vibrate(VibrationEffect.createWaveform(pattern, -1))
            } else {
                val v = context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    v?.vibrate(VibrationEffect.createWaveform(pattern, -1))
                } else {
                    v?.vibrate(pattern, -1)
                }
            }
        } catch (_: Exception) {
            // Vibrator unavailable on device
        }
    }
}
