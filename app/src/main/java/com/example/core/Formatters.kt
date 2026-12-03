package com.example.core

import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val localeId = Locale.forLanguageTag("id-ID")

fun formatRupiah(amount: Double): String {
    val formatter = NumberFormat.getCurrencyInstance(localeId).apply {
        maximumFractionDigits = 0
        minimumFractionDigits = 0
    }
    return formatter.format(amount)
}

fun formatRupiahCompact(amount: Double): String {
    return when {
        amount >= 1_000_000_000 -> String.format(localeId, "Rp %.1f M", amount / 1_000_000_000.0)
        amount >= 1_000_000 -> String.format(localeId, "Rp %.1f jt", amount / 1_000_000.0)
        amount >= 1_000 -> String.format(localeId, "Rp %.0f rb", amount / 1_000.0)
        else -> formatRupiah(amount)
    }
}

fun formatDateId(millis: Long): String {
    if (millis <= 0L) return "-"
    return SimpleDateFormat("dd MMM yyyy", localeId).format(Date(millis))
}

fun formatDateTimeId(millis: Long): String {
    if (millis <= 0L) return "-"
    return SimpleDateFormat("dd MMM yyyy, HH:mm", localeId).format(Date(millis))
}

fun currentMonthKey(): String {
    return SimpleDateFormat("yyyy-MM", Locale.US).format(Date())
}

fun monthLabelId(monthKey: String): String {
    return try {
        val parsed = SimpleDateFormat("yyyy-MM", Locale.US).parse(monthKey) ?: return monthKey
        SimpleDateFormat("MMMM yyyy", localeId).format(parsed)
    } catch (_: Exception) {
        monthKey
    }
}

fun calculateBabyAgeLabel(birthDateMillis: Long): String {
    if (birthDateMillis <= 0L) return "Usia belum diatur"
    val diffDays = ((System.currentTimeMillis() - birthDateMillis).coerceAtLeast(0L) / 86_400_000L).toInt()
    val months = diffDays / 30
    val days = diffDays % 30
    return when {
        months >= 12 -> "${months / 12} tahun ${months % 12} bulan"
        months > 0 -> "$months bulan $days hari"
        else -> "$diffDays hari"
    }
}

inline fun <reified T : Enum<T>> safeEnumValue(raw: String?, default: T): T {
    if (raw.isNullOrBlank()) return default
    return enumValues<T>().firstOrNull { it.name == raw } ?: default
}
