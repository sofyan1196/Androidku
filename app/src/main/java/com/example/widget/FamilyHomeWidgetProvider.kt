package com.example.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Build
import android.widget.RemoteViews
import com.example.MainActivity
import com.example.R
import com.example.data.model.LoveMessage
import com.example.data.model.WeeklyMealPlan
import java.util.Calendar

class FamilyHomeWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        for (appWidgetId in appWidgetIds) {
            renderWidget(context, appWidgetManager, appWidgetId)
        }
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == ACTION_REFRESH_WIDGET) {
            updateAllWidgets(context)
        }
    }

    companion object {
        private const val PREFS_NAME = "family_home_widget_prefs"
        private const val KEY_MENU_TITLE = "menu_title"
        private const val KEY_MENU_BODY = "menu_body"
        private const val KEY_LOVE_SENDER = "love_sender"
        private const val KEY_LOVE_BODY = "love_body"
        const val ACTION_REFRESH_WIDGET = "com.sofyan.ourlittlehome.ACTION_REFRESH_WIDGET"

        private val DAY_NAMES = listOf("Senin", "Selasa", "Rabu", "Kamis", "Jumat", "Sabtu", "Minggu")

        private fun currentDayIndexMondayZero(): Int {
            val calDay = Calendar.getInstance().get(Calendar.DAY_OF_WEEK)
            return when (calDay) {
                Calendar.MONDAY -> 0
                Calendar.TUESDAY -> 1
                Calendar.WEDNESDAY -> 2
                Calendar.THURSDAY -> 3
                Calendar.FRIDAY -> 4
                Calendar.SATURDAY -> 5
                else -> 6
            }
        }

        fun syncFromFamilyData(
            context: Context,
            mealPlans: List<WeeklyMealPlan>,
            loveMessages: List<LoveMessage>
        ) {
            val todayIdx = currentDayIndexMondayZero()
            val dayName = DAY_NAMES.getOrElse(todayIdx) { "Hari Ini" }
            val todayPlan = mealPlans.firstOrNull { it.dayIndex == todayIdx }

            val menuTitle = "Menu Hari Ini ($dayName)"
            val menuBody = if (todayPlan != null) {
                buildString {
                    if (todayPlan.breakfast.isNotBlank()) append("Pagi: ${todayPlan.breakfast}")
                    if (todayPlan.lunchMpasi.isNotBlank()) {
                        if (isNotEmpty()) append(" • ")
                        append("Siang/MPASI: ${todayPlan.lunchMpasi}")
                    }
                    if (todayPlan.dinner.isNotBlank()) {
                        if (isNotEmpty()) append(" • ")
                        append("Malam: ${todayPlan.dinner}")
                    }
                }.ifBlank { "Ketuk untuk mengisi menu hari ini di My Home." }
            } else {
                "Ketuk untuk mengisi jadwal makan & MPASI hari ini."
            }

            val featuredLove = loveMessages.firstOrNull { it.pinned } ?: loveMessages.firstOrNull()
            val loveSender = if (featuredLove != null) {
                "Pesan Cinta dari ${featuredLove.senderName}"
            } else {
                "Pesan Cinta Sofyan & Himmatul"
            }
            val loveBody = featuredLove?.message?.takeIf { it.isNotBlank() }
                ?: "Semoga hari ini penuh keberkahan dan senyum manis Alshamira."

            context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
                .putString(KEY_MENU_TITLE, menuTitle)
                .putString(KEY_MENU_BODY, menuBody)
                .putString(KEY_LOVE_SENDER, loveSender)
                .putString(KEY_LOVE_BODY, "\"$loveBody\"")
                .apply()

            updateAllWidgets(context)
        }

        fun updateAllWidgets(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val component = ComponentName(context, FamilyHomeWidgetProvider::class.java)
            val ids = manager.getAppWidgetIds(component)
            for (id in ids) {
                renderWidget(context, manager, id)
            }
        }

        fun requestPinWidget(context: Context): Boolean {
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return false
            val manager = AppWidgetManager.getInstance(context)
            if (!manager.isRequestPinAppWidgetSupported) return false
            val component = ComponentName(context, FamilyHomeWidgetProvider::class.java)
            val callback = PendingIntent.getBroadcast(
                context,
                7701,
                Intent(context, FamilyHomeWidgetProvider::class.java).apply {
                    action = ACTION_REFRESH_WIDGET
                },
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            return manager.requestPinAppWidget(component, null, callback)
        }

        private fun renderWidget(
            context: Context,
            appWidgetManager: AppWidgetManager,
            appWidgetId: Int
        ) {
            val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val dayName = DAY_NAMES.getOrElse(currentDayIndexMondayZero()) { "Hari Ini" }
            val menuTitle = prefs.getString(KEY_MENU_TITLE, "Menu Hari Ini ($dayName)") ?: "Menu Hari Ini"
            val menuBody = prefs.getString(
                KEY_MENU_BODY,
                "Ketuk untuk mengisi menu keluarga & MPASI Alshamira."
            ) ?: ""
            val loveSender = prefs.getString(KEY_LOVE_SENDER, "Pesan Cinta Keluarga") ?: "Pesan Cinta"
            val loveBody = prefs.getString(
                KEY_LOVE_BODY,
                "\"Terima kasih sudah selalu merawat rumah kecil kita dengan penuh cinta.\""
            ) ?: ""

            val openAppIntent = PendingIntent.getActivity(
                context,
                appWidgetId,
                Intent(context, MainActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                },
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val refreshIntent = PendingIntent.getBroadcast(
                context,
                appWidgetId + 3000,
                Intent(context, FamilyHomeWidgetProvider::class.java).apply {
                    action = ACTION_REFRESH_WIDGET
                },
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val views = RemoteViews(context.packageName, R.layout.widget_family_home).apply {
                setTextViewText(R.id.widget_menu_title, menuTitle)
                setTextViewText(R.id.widget_menu_body, menuBody)
                setTextViewText(R.id.widget_love_sender, loveSender)
                setTextViewText(R.id.widget_love_body, loveBody)
                setOnClickPendingIntent(R.id.widget_root, openAppIntent)
                setOnClickPendingIntent(R.id.widget_refresh_btn, refreshIntent)
            }

            appWidgetManager.updateAppWidget(appWidgetId, views)
        }
    }
}
