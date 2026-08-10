
package br.com.monitor.prefixado2032

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.os.Build

object NotificationHelper {
    private var context: Context? = null

    fun init(ctx: Context) { context = ctx.applicationContext }

    fun notify(level: Double, current: Double) {
        val c = context ?: return
        val manager = c.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val channelId = "prefixado2032_alerts"

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                channelId,
                "Alertas Prefixado 2032",
                NotificationManager.IMPORTANCE_HIGH
            )
            channel.setSound(
                RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION),
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_NOTIFICATION)
                    .build()
            )
            manager.createNotificationChannel(channel)
        }

        val builder = if (Build.VERSION.SDK_INT >= 26) {
            android.app.Notification.Builder(c, channelId)
        } else {
            android.app.Notification.Builder(c)
        }

        builder
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle("Tesouro Prefixado 2032")
            .setContentText(
                "Faixa de %.2f%% atingida. Atual: %.2f%% a.a."
                    .format(level, current).replace(".", ",")
            )
            .setAutoCancel(true)
            .setDefaults(android.app.Notification.DEFAULT_ALL)

        manager.notify(("%.2f".format(level)).hashCode(), builder.build())
    }
}
