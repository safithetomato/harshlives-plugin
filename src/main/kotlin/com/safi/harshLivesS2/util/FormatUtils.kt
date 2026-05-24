package com.safi.harshLivesS2.util

object FormatUtils {
    fun formatTime(minutes: Long, seconds: Long): String {
        return String.format("%02d:%02d", minutes, seconds)
    }

    fun formatClock(hours: Long, minutes: Long, seconds: Long): String {
        return String.format("%02d:%02d:%02d", hours, minutes, seconds)
    }
    fun formatClock(totalInSeconds: Int): String {
        val hours = totalInSeconds / 3600
        val minutes = (totalInSeconds % 3600) / 60
        val seconds = totalInSeconds % 60

        return String.format("%02d:%02d:%02d", hours, minutes, seconds)
    }

    fun formatClock(totalInSeconds: Long): String {
        val hours = totalInSeconds / 3600
        val minutes = (totalInSeconds % 3600) / 60
        val seconds = totalInSeconds % 60

        return String.format("%02d:%02d:%02d", hours, minutes, seconds)
    }

}