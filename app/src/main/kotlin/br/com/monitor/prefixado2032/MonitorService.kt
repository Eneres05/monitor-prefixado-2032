
package br.com.monitor.prefixado2032

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Intent
import android.os.IBinder
import kotlinx.coroutines.*
import java.util.Calendar
import java.util.TimeZone

class MonitorService : Service() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        NotificationHelper.init(this)
        createChannel()
        startForeground(1001, baseNotification())

        scope.launch {
            while (isActive) {
                if (isTradingWindow()) {
                    try { MonitorEngine.update(MonitorEngine.load()) } catch (_: Exception) {}
                }
                delay(10 * 60 * 1000L)
            }
        }
    }

    // Janela definida para o monitor: dias de cotação, 09:30–18:00,
    // horário de Brasília.
    private fun isTradingWindow(): Boolean {
        val cal = Calendar.getInstance(TimeZone.getTimeZone("America/Sao_Paulo"))
        val dow = cal.get(Calendar.DAY_OF_WEEK)
        if (dow == Calendar.SATURDAY || dow == Calendar.SUNDAY) return false

        val year = cal.get(Calendar.YEAR)
        val month = cal.get(Calendar.MONTH) + 1
        val day = cal.get(Calendar.DAY_OF_MONTH)
        if (isNoQuoteDay(year, month, day)) return false

        val minutes = cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE)
        return minutes in (9 * 60 + 30)..(18 * 60)
    }

    private fun isNoQuoteDay(year: Int, month: Int, day: Int): Boolean {
        // Feriados nacionais de data fixa.
        val fixed = setOf(
            1 to 1,    // Confraternização Universal
            4 to 21,   // Tiradentes
            5 to 1,    // Dia do Trabalho
            9 to 7,    // Independência
            10 to 12,  // Nossa Senhora Aparecida
            11 to 2,   // Finados
            11 to 15,  // Proclamação da República
            11 to 20,  // Consciência Negra
            12 to 25   // Natal
        )
        if ((month to day) in fixed) return true

        // Dias de 2026 sem negociação usados pelo monitor.
        if (year == 2026) {
            val movable = setOf(
                2 to 16, // Carnaval
                2 to 17, // Carnaval
                4 to 3,  // Sexta-feira Santa
                6 to 4   // Corpus Christi
            )
            if ((month to day) in movable) return true
        }
        return false
    }

    private fun createChannel() {
        val manager = getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(
            NotificationChannel(
                "prefixado_service",
                "Monitoramento Prefixado 2032",
                NotificationManager.IMPORTANCE_LOW
            )
        )
    }

    private fun baseNotification(): Notification =
        Notification.Builder(this, "prefixado_service")
            .setSmallIcon(android.R.drawable.ic_menu_info_details)
            .setContentTitle("Prefixado 2032")
            .setContentText("Monitoramento: 09:30–18:00, dias de cotação")
            .setOngoing(true)
            .build()

    override fun onDestroy() {
        scope.cancel()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null
}
