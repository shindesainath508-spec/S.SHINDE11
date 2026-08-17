package com.example.notifications

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.example.MainActivity
import com.example.R
import com.example.data.model.AlertSeverity
import com.example.data.model.SevereAlert

class SevereWeatherNotificationHelper(private val context: Context) {

    companion object {
        const val CHANNEL_ID_SEVERE = "severe_weather_alerts_channel"
        const val CHANNEL_NAME_SEVERE = "Severe Weather Alerts"
        const val CHANNEL_DESC_SEVERE = "Notifications for extreme weather emergencies and threshold breaches."
    }

    init {
        createNotificationChannels()
    }

    private fun createNotificationChannels() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID_SEVERE,
                CHANNEL_NAME_SEVERE,
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = CHANNEL_DESC_SEVERE
                enableVibration(true)
                enableLights(true)
            }
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            manager.createNotificationChannel(channel)
        }
    }

    fun showSevereWeatherNotification(alert: SevereAlert, locationName: String) {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra("EXTRA_ALERT_ID", alert.id)
            putExtra("EXTRA_LOCATION_NAME", locationName)
        }

        val pendingIntent = PendingIntent.getActivity(
            context,
            alert.id.hashCode(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val severityEmoji = when (alert.severity) {
            AlertSeverity.EXTREME -> "🚨"
            AlertSeverity.SEVERE -> "⚠️"
            AlertSeverity.WARNING -> "⚡"
            AlertSeverity.INFO -> "ℹ️"
        }

        val notification = NotificationCompat.Builder(context, CHANNEL_ID_SEVERE)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle("$severityEmoji ${alert.title} - $locationName")
            .setContentText(alert.description)
            .setStyle(NotificationCompat.BigTextStyle().bigText("${alert.description}\n\nMeasured: ${alert.triggerValue} | Threshold: ${alert.thresholdValue}"))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        try {
            NotificationManagerCompat.from(context).notify(alert.id.hashCode(), notification)
        } catch (e: SecurityException) {
            // Permission not granted
        }
    }

    fun showTestNotification() {
        val testAlert = SevereAlert(
            id = "test_alert_${System.currentTimeMillis()}",
            title = "Severe Weather Test Alert",
            description = "High wind gusts of 62 km/h and rapid barometric drop detected in your monitored zone.",
            severity = AlertSeverity.SEVERE,
            triggerValue = "62 km/h",
            thresholdValue = "> 45 km/h"
        )
        showSevereWeatherNotification(testAlert, "Current Location")
    }
}
