package com.example.notifications

import android.Manifest
import android.app.AlarmManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.data.local.AlarmToneMode
import java.util.Calendar

object FamilyAlarmManager {

    const val CHANNEL_MUSICAL_ALARM = "family_musical_alarm_v1"
    const val CHANNEL_RINGTONE_ALARM = "family_ringtone_alarm_v1"
    const val CHANNEL_GENTLE_REMINDER = "family_gentle_reminder_v1"
    const val CHANNEL_COUPLE_CHAT = "family_couple_chat_v1"
    const val CHANNEL_LOVE_CAPSULE = "family_love_capsule_v1"
    const val CHANNEL_ALSHAMIRA_UPDATES = "family_alshamira_updates_v1"

    const val ACTION_TRIGGER_ALARM = "com.sofyan.ourlittlehome.ACTION_TRIGGER_ALARM"
    const val ACTION_DISMISS_ALARM = "com.sofyan.ourlittlehome.ACTION_DISMISS_ALARM"
    const val ACTION_SNOOZE_ALARM = "com.sofyan.ourlittlehome.ACTION_SNOOZE_ALARM"

    const val EXTRA_ALARM_ID = "extra_alarm_id"
    const val EXTRA_TITLE = "extra_title"
    const val EXTRA_BODY = "extra_body"
    const val EXTRA_TONE_MODE = "extra_tone_mode"
    const val EXTRA_TARGET_ROUTE = "extra_target_route"

    fun hasNotificationPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun ensureNotificationChannels(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        val alarmSoundUri = resolveToneUri(AlarmToneMode.MUSICAL_ALARM)
        val alarmAudioAttrs = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_ALARM)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()

        val musicalChannel = NotificationChannel(
            CHANNEL_MUSICAL_ALARM,
            "Alarm Musik Keluarga",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Pengingat berbunyi seperti alarm musik untuk jadwal penting & imunisasi Alshamira"
            setSound(alarmSoundUri, alarmAudioAttrs)
            enableVibration(true)
            vibrationPattern = longArrayOf(0L, 450L, 250L, 450L, 250L, 650L)
            setBypassDnd(true)
            lockscreenVisibility = Notification.VISIBILITY_PUBLIC
        }

        val ringtoneSoundUri = resolveToneUri(AlarmToneMode.RINGTONE)
        val ringtoneAudioAttrs = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_NOTIFICATION_RINGTONE)
            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
            .build()

        val ringtoneChannel = NotificationChannel(
            CHANNEL_RINGTONE_ALARM,
            "Nada Dering Keluarga",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Pengingat keluarga dengan nada dering HP"
            setSound(ringtoneSoundUri, ringtoneAudioAttrs)
            enableVibration(true)
            vibrationPattern = longArrayOf(0L, 350L, 200L, 350L)
            lockscreenVisibility = Notification.VISIBILITY_PUBLIC
        }

        val gentleUri = resolveToneUri(AlarmToneMode.GENTLE_CHIME)
        val gentleChannel = NotificationChannel(
            CHANNEL_GENTLE_REMINDER,
            "Pengingat Lembut",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Notifikasi lembut untuk rutinitas harian & pesan rumah tangga"
            setSound(
                gentleUri,
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_NOTIFICATION)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build()
            )
            enableVibration(true)
        }

        val chatSoundAttrs = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_NOTIFICATION_COMMUNICATION_INSTANT)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()

        val coupleChatChannel = NotificationChannel(
            CHANNEL_COUPLE_CHAT,
            context.getString(R.string.notif_channel_couple_chat_name),
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = context.getString(R.string.notif_channel_couple_chat_desc)
            setSound(gentleUri, chatSoundAttrs)
            enableVibration(true)
            vibrationPattern = longArrayOf(0L, 140L, 90L, 220L)
            enableLights(true)
            lockscreenVisibility = Notification.VISIBILITY_PUBLIC
        }

        val loveCapsuleChannel = NotificationChannel(
            CHANNEL_LOVE_CAPSULE,
            context.getString(R.string.notif_channel_love_capsule_name),
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = context.getString(R.string.notif_channel_love_capsule_desc)
            setSound(
                gentleUri,
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_NOTIFICATION)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build()
            )
            enableVibration(true)
            vibrationPattern = longArrayOf(0L, 180L, 120L, 180L)
            lockscreenVisibility = Notification.VISIBILITY_PUBLIC
        }

        val alshamiraUpdatesChannel = NotificationChannel(
            CHANNEL_ALSHAMIRA_UPDATES,
            context.getString(R.string.notif_channel_alshamira_name),
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = context.getString(R.string.notif_channel_alshamira_desc)
            setSound(
                gentleUri,
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_NOTIFICATION)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build()
            )
            enableVibration(true)
            lockscreenVisibility = Notification.VISIBILITY_PUBLIC
        }

        manager.createNotificationChannels(
            listOf(
                musicalChannel,
                ringtoneChannel,
                gentleChannel,
                coupleChatChannel,
                loveCapsuleChannel,
                alshamiraUpdatesChannel
            )
        )
    }

    fun resolveToneUri(toneMode: AlarmToneMode): Uri {
        val alarm = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
        val ringtone = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE)
        val notif = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
        return when (toneMode) {
            AlarmToneMode.MUSICAL_ALARM -> alarm ?: ringtone ?: notif
            AlarmToneMode.RINGTONE -> ringtone ?: notif ?: alarm
            AlarmToneMode.GENTLE_CHIME -> notif ?: ringtone ?: alarm
        }
    }

    fun scheduleAlarmAt(
        context: Context,
        alarmId: Int,
        triggerAtMillis: Long,
        title: String,
        body: String,
        toneMode: AlarmToneMode = AlarmToneMode.MUSICAL_ALARM,
        targetRoute: String = "dashboard"
    ) {
        ensureNotificationChannels(context)
        val safeTrigger = triggerAtMillis.coerceAtLeast(System.currentTimeMillis() + 2000L)
        val intent = Intent(context, FamilyAlarmReceiver::class.java).apply {
            action = ACTION_TRIGGER_ALARM
            putExtra(EXTRA_ALARM_ID, alarmId)
            putExtra(EXTRA_TITLE, title)
            putExtra(EXTRA_BODY, body)
            putExtra(EXTRA_TONE_MODE, toneMode.name)
            putExtra(EXTRA_TARGET_ROUTE, targetRoute)
        }
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            alarmId,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && alarmManager.canScheduleExactAlarms()) {
                alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, safeTrigger, pendingIntent)
            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, safeTrigger, pendingIntent)
            } else {
                alarmManager.set(AlarmManager.RTC_WAKEUP, safeTrigger, pendingIntent)
            }
        } catch (_: SecurityException) {
            alarmManager.set(AlarmManager.RTC_WAKEUP, safeTrigger, pendingIntent)
        }
    }

    fun scheduleDailyRoutineAlarm(
        context: Context,
        hour: Int,
        minute: Int,
        toneMode: AlarmToneMode
    ) {
        ensureNotificationChannels(context)
        val calendar = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, hour.coerceIn(0, 23))
            set(Calendar.MINUTE, minute.coerceIn(0, 59))
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            if (timeInMillis <= System.currentTimeMillis()) {
                add(Calendar.DAY_OF_YEAR, 1)
            }
        }
        val intent = Intent(context, FamilyAlarmReceiver::class.java).apply {
            action = ACTION_TRIGGER_ALARM
            putExtra(EXTRA_ALARM_ID, 9001)
            putExtra(EXTRA_TITLE, "Pengingat Harian Rumah Kecil Kita")
            putExtra(EXTRA_BODY, "Waktunya cek vitamin, jadwal Alshamira, dan menu keluarga hari ini.")
            putExtra(EXTRA_TONE_MODE, toneMode.name)
        }
        val pi = PendingIntent.getBroadcast(
            context,
            9001,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        alarmManager.setInexactRepeating(
            AlarmManager.RTC_WAKEUP,
            calendar.timeInMillis,
            AlarmManager.INTERVAL_DAY,
            pi
        )
    }

    fun cancelDailyRoutineAlarm(context: Context) {
        val intent = Intent(context, FamilyAlarmReceiver::class.java).apply {
            action = ACTION_TRIGGER_ALARM
        }
        val pi = PendingIntent.getBroadcast(
            context,
            9001,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        alarmManager.cancel(pi)
    }

    fun triggerImmediateNotification(
        context: Context,
        alarmId: Int,
        title: String,
        body: String,
        toneMode: AlarmToneMode
    ) {
        ensureNotificationChannels(context)
        showAlarmNotification(context, alarmId, title, body, toneMode)
    }

    internal fun showAlarmNotification(
        context: Context,
        alarmId: Int,
        title: String,
        body: String,
        toneMode: AlarmToneMode,
        targetRoute: String = "dashboard"
    ) {
        if (!hasNotificationPermission(context)) return
        ensureNotificationChannels(context)

        val channelId = when (toneMode) {
            AlarmToneMode.MUSICAL_ALARM -> CHANNEL_MUSICAL_ALARM
            AlarmToneMode.RINGTONE -> CHANNEL_RINGTONE_ALARM
            AlarmToneMode.GENTLE_CHIME -> CHANNEL_GENTLE_REMINDER
        }

        val openAppIntent = PendingIntent.getActivity(
            context,
            alarmId,
            Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
                putExtra(EXTRA_TARGET_ROUTE, targetRoute)
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val dismissIntent = PendingIntent.getBroadcast(
            context,
            alarmId + 10000,
            Intent(context, FamilyAlarmReceiver::class.java).apply {
                action = ACTION_DISMISS_ALARM
                putExtra(EXTRA_ALARM_ID, alarmId)
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val snoozeIntent = PendingIntent.getBroadcast(
            context,
            alarmId + 20000,
            Intent(context, FamilyAlarmReceiver::class.java).apply {
                action = ACTION_SNOOZE_ALARM
                putExtra(EXTRA_ALARM_ID, alarmId)
                putExtra(EXTRA_TITLE, title)
                putExtra(EXTRA_BODY, body)
                putExtra(EXTRA_TONE_MODE, toneMode.name)
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val builder = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.mipmap.ic_launcher_round)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setCategory(
                if (toneMode == AlarmToneMode.GENTLE_CHIME) NotificationCompat.CATEGORY_REMINDER
                else NotificationCompat.CATEGORY_ALARM
            )
            .setSound(resolveToneUri(toneMode))
            .setContentIntent(openAppIntent)
            .setAutoCancel(true)
            .addAction(0, "Matikan", dismissIntent)
            .addAction(0, "Tunda 10 mnt", snoozeIntent)

        val notification = builder.build().apply {
            if (toneMode == AlarmToneMode.MUSICAL_ALARM) {
                flags = flags or Notification.FLAG_INSISTENT
            }
        }

        try {
            NotificationManagerCompat.from(context).notify(alarmId, notification)
        } catch (_: SecurityException) {
            // Ignored when permission revoked
        }
    }

    private var activePreviewRingtone: android.media.Ringtone? = null

    fun playPreviewTone(context: Context, toneMode: AlarmToneMode) {
        stopPreviewTone()
        try {
            val uri = resolveToneUri(toneMode)
            val ringtone = RingtoneManager.getRingtone(context.applicationContext, uri)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                ringtone?.isLooping = false
            }
            ringtone?.play()
            activePreviewRingtone = ringtone
        } catch (_: Exception) {
            // Device may lack ringtone provider
        }
    }

    fun stopPreviewTone() {
        try {
            activePreviewRingtone?.stop()
        } catch (_: Exception) {
        } finally {
            activePreviewRingtone = null
        }
    }
}

class FamilyAlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val alarmId = intent.getIntExtra(FamilyAlarmManager.EXTRA_ALARM_ID, 1001)
        when (intent.action) {
            FamilyAlarmManager.ACTION_DISMISS_ALARM -> {
                NotificationManagerCompat.from(context).cancel(alarmId)
            }
            FamilyAlarmManager.ACTION_SNOOZE_ALARM -> {
                NotificationManagerCompat.from(context).cancel(alarmId)
                val title = intent.getStringExtra(FamilyAlarmManager.EXTRA_TITLE) ?: "Pengingat Keluarga"
                val body = intent.getStringExtra(FamilyAlarmManager.EXTRA_BODY) ?: "Waktunya cek jadwal keluarga."
                val modeName = intent.getStringExtra(FamilyAlarmManager.EXTRA_TONE_MODE)
                val targetRoute = intent.getStringExtra(FamilyAlarmManager.EXTRA_TARGET_ROUTE) ?: "dashboard"
                val toneMode = AlarmToneMode.entries.firstOrNull { it.name == modeName }
                    ?: AlarmToneMode.MUSICAL_ALARM
                FamilyAlarmManager.scheduleAlarmAt(
                    context = context,
                    alarmId = alarmId,
                    triggerAtMillis = System.currentTimeMillis() + 10 * 60_000L,
                    title = title,
                    body = body,
                    toneMode = toneMode,
                    targetRoute = targetRoute
                )
            }
            FamilyAlarmManager.ACTION_TRIGGER_ALARM -> {
                val title = intent.getStringExtra(FamilyAlarmManager.EXTRA_TITLE) ?: "Pengingat Keluarga"
                val body = intent.getStringExtra(FamilyAlarmManager.EXTRA_BODY) ?: "Ada agenda penting untuk keluarga kita."
                val modeName = intent.getStringExtra(FamilyAlarmManager.EXTRA_TONE_MODE)
                val targetRoute = intent.getStringExtra(FamilyAlarmManager.EXTRA_TARGET_ROUTE) ?: "dashboard"
                val toneMode = AlarmToneMode.entries.firstOrNull { it.name == modeName }
                    ?: AlarmToneMode.MUSICAL_ALARM
                FamilyAlarmManager.showAlarmNotification(context, alarmId, title, body, toneMode, targetRoute)
            }
        }
    }
}
