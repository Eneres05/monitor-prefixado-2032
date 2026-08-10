
package br.com.monitor.prefixado2032

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*

class MainActivity : ComponentActivity() {
    private val notificationPermission =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) {}

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        NotificationHelper.init(this)
        ContextCompat.startForegroundService(this, Intent(this, MonitorService::class.java))

        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
            != PackageManager.PERMISSION_GRANTED) {
            notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
        }

        setContent {
            MaterialTheme {
                MonitorScreen()
            }
        }
    }
}

@Composable
fun MonitorScreen() {
    val scope = rememberCoroutineScope()
    var state by remember { mutableStateOf(MonitorState()) }
    var loading by remember { mutableStateOf(false) }

    fun refresh() {
        scope.launch {
            loading = true
            state = MonitorEngine.update(state)
            loading = false
        }
    }

    LaunchedEffect(Unit) {
        state = MonitorEngine.load()
        refresh()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(18.dp)
    ) {
        Text("Tesouro Prefixado 2032", style = MaterialTheme.typography.titleLarge)
        Spacer(Modifier.height(4.dp))
        Text(
            state.current?.let { "%.2f%% a.a.".format(it).replace(".", ",") } ?: "--,--%",
            style = MaterialTheme.typography.displaySmall
        )
        Text(state.trend, style = MaterialTheme.typography.bodyMedium)

        Spacer(Modifier.height(12.dp))

        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(12.dp)) {
                Text("Tendência intradiária", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(8.dp))
                RateChart(state.history)
            }
        }

        Spacer(Modifier.height(12.dp))

        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            MetricCard("Máxima", state.max)
            MetricCard("Mínima", state.min)
        }

        Spacer(Modifier.height(10.dp))
        Text("Faixas de alerta", style = MaterialTheme.typography.titleMedium)
        listOf(14.60, 14.70, 14.80, 14.90, 15.00).forEach { level ->
            val reached = state.alerted.contains(level)
            Card(Modifier.fillMaxWidth().padding(vertical = 3.dp)) {
                Row(
                    Modifier.padding(10.dp).fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(if (reached) "✓  %.2f%%".format(level).replace(".", ",")
                         else "○  %.2f%%".format(level).replace(".", ","))
                    Text(if (reached) "atingida hoje" else "aguardando")
                }
            }
        }

        Spacer(Modifier.height(10.dp))
        Text("Última atualização: ${state.updatedAt ?: "--"}")
        Text("Próxima leitura: ${state.nextUpdate ?: "--"}")

        Spacer(Modifier.height(12.dp))
        Button(onClick = { refresh() }, enabled = !loading, modifier = Modifier.fillMaxWidth()) {
            Text(if (loading) "Atualizando..." else "Atualizar agora")
        }

        Spacer(Modifier.height(12.dp))
        Text(
            "Atualização automática: a cada 10 minutos, de segunda a sexta, das 09:30 às 18:00, exceto nos dias sem cotação cadastrados. O serviço em primeiro plano precisa estar ativado para tentar manter o monitoramento.",
            style = MaterialTheme.typography.bodySmall
        )
    }
}

@androidx.compose.runtime.Composable
fun MetricCard(label: String, value: Double?) {
    Card(
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(10.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium
            )

            Text(
                text = value?.let {
                    "%.2f%%".format(it).replace(".", ",")
                } ?: "--"
            )
        }
    }
}

@Composable
fun RateChart(history: List<Reading>) {
    val values = history.map { it.rate }
    if (values.size < 2) {
        Text("Aguardando mais leituras para desenhar a tendência.")
        return
    }
    val min = minOf(values.minOrNull() ?: 14.5, 14.60) - 0.03
    val max = maxOf(values.maxOrNull() ?: 15.0, 15.00) + 0.03

    Canvas(Modifier.fillMaxWidth().height(180.dp)) {
        val left = 8f
        val top = 8f
        val right = size.width - 8f
        val bottom = size.height - 8f
        val w = right - left
        val h = bottom - top

        fun x(i: Int) = if (values.size == 1) left else left + i.toFloat() / (values.size - 1) * w
        fun y(v: Double) = top + ((max - v) / (max - min)).toFloat() * h

        listOf(14.60, 14.70, 14.80, 14.90, 15.00).forEach { level ->
            drawLine(
                Color.LightGray,
                Offset(left, y(level)),
                Offset(right, y(level)),
                strokeWidth = 1f
            )
        }

        for (i in 0 until values.size - 1) {
            drawLine(
                Color(0xFF1F5F8B),
                Offset(x(i), y(values[i])),
                Offset(x(i + 1), y(values[i + 1])),
                strokeWidth = 5f
            )
        }
    }
}

data class Reading(val time: Long, val rate: Double)

data class MonitorState(
    val current: Double? = null,
    val min: Double? = null,
    val max: Double? = null,
    val history: List<Reading> = emptyList(),
    val alerted: Set<Double> = emptySet(),
    val trend: String = "Tendência: --",
    val updatedAt: String? = null,
    val nextUpdate: String? = null
)
