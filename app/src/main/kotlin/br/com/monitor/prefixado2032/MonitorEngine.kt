
package br.com.monitor.prefixado2032

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.*

object MonitorEngine {
    private val thresholds = listOf(14.60, 14.70, 14.80, 14.90, 15.00)

    suspend fun load(): MonitorState = MonitorStore.load()

    suspend fun update(old: MonitorState): MonitorState = withContext(Dispatchers.IO) {
        val rate = TesouroRepository.fetchPrefixado2032Rate()
        val now = System.currentTimeMillis()
        val date = SimpleDateFormat("dd/MM/yyyy HH:mm:ss", Locale("pt", "BR")).format(Date(now))

        val history = (old.history + Reading(now, rate)).takeLast(100)
        val min = history.minOfOrNull { it.rate }
        val max = history.maxOfOrNull { it.rate }

        val newlyReached = thresholds.filter { rate >= it && !old.alerted.contains(it) }.toSet()
        newlyReached.forEach { NotificationHelper.notify(it, rate) }

        val trend = if (history.size < 3) {
            "Tendência: aguardando leituras"
        } else {
            val recent = history.takeLast(minOf(5, history.size))
            val delta = recent.last().rate - recent.first().rate
            when {
                delta > 0.015 -> "📈 Tendência: ALTA"
                delta < -0.015 -> "📉 Tendência: BAIXA"
                else -> "➡️ Tendência: ESTÁVEL"
            }
        }

        val next = SimpleDateFormat("HH:mm:ss", Locale("pt", "BR"))
            .format(Date(now + 10 * 60 * 1000))

        val state = MonitorState(
            current = rate,
            min = min,
            max = max,
            history = history,
            alerted = old.alerted + newlyReached,
            trend = trend,
            updatedAt = date,
            nextUpdate = next
        )
        MonitorStore.save(state)
        state
    }
}
