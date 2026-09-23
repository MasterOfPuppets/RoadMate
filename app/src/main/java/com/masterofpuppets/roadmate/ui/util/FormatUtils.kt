package com.masterofpuppets.roadmate.ui.util

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.max

object FormatUtils {

    fun formatDurationHms(totalSeconds: Long): String {
        val safeSeconds = max(0L, totalSeconds)
        val hours = safeSeconds / 3600
        val minutes = (safeSeconds % 3600) / 60
        val seconds = safeSeconds % 60
        return String.format(Locale.getDefault(), "%02d:%02d:%02d", hours, minutes, seconds)
    }

    fun formatDurationCompact(totalSeconds: Long): String {
        val safeSeconds = max(0L, totalSeconds)
        val hours = safeSeconds / 3600
        val minutes = (safeSeconds % 3600) / 60
        val seconds = safeSeconds % 60

        return when {
            hours > 0 -> String.format(Locale.getDefault(), "%dh %02dm", hours, minutes)
            minutes > 0 -> String.format(Locale.getDefault(), "%dm %02ds", minutes, seconds)
            else -> String.format(Locale.getDefault(), "%ds", seconds)
        }
    }

    fun formatDistanceKm(distanceMeters: Double): String {
        val km = distanceMeters / 1000.0
        return String.format(Locale.getDefault(), "%.1f", km)
    }

    fun formatSpeed(speedKmh: Double): String {
        return String.format(Locale.getDefault(), "%.0f", max(0.0, speedKmh))
    }

    fun formatSpeedDecimal(speedKmh: Double): String {
        return String.format(Locale.getDefault(), "%.1f", max(0.0, speedKmh))
    }

    fun formatDateTime(epochMillis: Long): String {
        if (epochMillis <= 0L) return "-"
        val sdf = SimpleDateFormat("MMM dd, yyyy • HH:mm", Locale.getDefault())
        return sdf.format(Date(epochMillis))
    }

    fun formatTimeOnly(epochMillis: Long): String {
        if (epochMillis <= 0L) return "-"
        val sdf = SimpleDateFormat("HH:mm:ss", Locale.getDefault())
        return sdf.format(Date(epochMillis))
    }
}
