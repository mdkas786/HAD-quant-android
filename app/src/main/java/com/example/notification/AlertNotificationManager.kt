package com.example.notification

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.os.Build
import androidx.core.app.NotificationCompat
import com.example.MainActivity
import com.example.data.model.PriceAlert
import kotlin.math.abs

class AlertNotificationManager(private val context: Context) {

    private val notificationManager =
        context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

    companion object {
        const val CHANNEL_PROFIT = "profit_alert_channel"
        const val CHANNEL_LOSS = "loss_alert_channel"
        const val CHANNEL_BOT = "bot_status_channel"
        
        const val NOTIFICATION_ID_BOT = 1001
        const val NOTIFICATION_ID_ALERT_OFFSET = 2000
    }

    init {
        createNotificationChannels()
    }

    private fun createNotificationChannels() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val alarmSound = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
                ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)

            val audioAttributes = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_ALARM)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()

            // 1. Take Profit Channel
            val profitChannel = NotificationChannel(
                CHANNEL_PROFIT,
                "HAD Profit Alerts",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Fires when quantitative targets are met on the upside."
                enableLights(true)
                lightColor = Color.GREEN
                enableVibration(true)
                vibrationPattern = longArrayOf(0, 500, 200, 500, 200, 500)
                setSound(alarmSound, audioAttributes)
            }

            // 2. Stop Loss Channel
            val lossChannel = NotificationChannel(
                CHANNEL_LOSS,
                "HAD Loss Alerts",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Fires when stop-loss limits are breached on the downside."
                enableLights(true)
                lightColor = Color.RED
                enableVibration(true)
                vibrationPattern = longArrayOf(0, 1000, 300, 1000, 300, 1000)
                setSound(alarmSound, audioAttributes)
            }

            // 3. Bot Status Channel
            val botChannel = NotificationChannel(
                CHANNEL_BOT,
                "HAD Bot Active Tracker",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Ongoing notification displaying background market engine status."
                enableLights(false)
                enableVibration(false)
                setSound(null, null)
            }

            notificationManager.createNotificationChannel(profitChannel)
            notificationManager.createNotificationChannel(lossChannel)
            notificationManager.createNotificationChannel(botChannel)
        }
    }

    // Build the ongoing notification for the foreground bot service
    fun buildBotNotification(monitoredCount: Int, statusText: String): Notification {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            0,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        return NotificationCompat.Builder(context, CHANNEL_BOT)
            .setContentTitle("HAD Quant Bot Active 24/7")
            .setContentText("Monitoring $monitoredCount assets · $statusText")
            .setSmallIcon(com.example.R.drawable.ic_notification)
            .setOngoing(true)
            .setContentIntent(pendingIntent)
            .setCategory(NotificationCompat.CATEGORY_SERVICE)
            .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)
            .build()
    }

    // Fire alert when Take Profit target hit
    fun fireProfitNotification(alert: PriceAlert, currentPrice: Double) {
        val pnl = alert.pnl(currentPrice)
        val pnlPct = alert.pnlPercent(currentPrice)
        val invested = alert.investedUsd

        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            putExtra("navigate_to", "alerts")
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            alert.id.hashCode(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_PROFIT)
            .setSmallIcon(com.example.R.drawable.ic_notification)
            .setContentTitle("🚀 TAKE PROFIT HIT — ${alert.coinSymbol}")
            .setContentText("${alert.coinName} hit $${String.format("%,.2f", currentPrice)}. Target: $${String.format("%,.2f", alert.takeProfitUsd)}")
            .setStyle(
                NotificationCompat.BigTextStyle().bigText(
                    "Profit: +$${String.format("%,.2f", pnl)} (+${String.format("%.2f", pnlPct)}%) on your $${String.format("%,.2f", invested)} investment. Tap to view custom indicators."
                )
            )
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .build()

        notificationManager.notify(NOTIFICATION_ID_ALERT_OFFSET + alert.id.hashCode(), notification)
    }

    // Fire alert when Stop Loss target hit
    fun fireLossNotification(alert: PriceAlert, currentPrice: Double) {
        val pnl = alert.pnl(currentPrice)
        val pnlPct = alert.pnlPercent(currentPrice)

        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            putExtra("navigate_to", "alerts")
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            alert.id.hashCode(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_LOSS)
            .setSmallIcon(com.example.R.drawable.ic_notification)
            .setContentTitle("🛑 STOP LOSS TRIGGERED — ${alert.coinSymbol}")
            .setContentText("${alert.coinName} dropped to $${String.format("%,.2f", currentPrice)}. Stop: $${String.format("%,.2f", alert.stopLossUsd)}")
            .setStyle(
                NotificationCompat.BigTextStyle().bigText(
                    "Loss: -$${String.format("%,.2f", abs(pnl))} (${String.format("%.2f", pnlPct)}%). Recommend exiting quantitative position or adjusting bounds."
                )
            )
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .build()

        notificationManager.notify(NOTIFICATION_ID_ALERT_OFFSET + alert.id.hashCode(), notification)
    }
}
