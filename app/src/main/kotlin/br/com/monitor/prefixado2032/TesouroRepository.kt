
package br.com.monitor.prefixado2032

import java.net.HttpURLConnection
import java.net.URL
import java.util.regex.Pattern

object TesouroRepository {
    private const val URL_JSON =
        "https://www.tesourodireto.com.br/json/br/com/b3/tesourodireto/service/api/treasurybondsinfo.json"

    fun fetchPrefixado2032Rate(): Double {
        val connection = (URL(URL_JSON).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 15000
            readTimeout = 15000
            setRequestProperty("Cache-Control", "no-cache")
        }
        connection.inputStream.use { input ->
            val body = input.bufferedReader().readText()
            return parseRate(body)
        }
    }

    private fun parseRate(body: String): Double {
        // The official JSON structure can change. This parser intentionally searches
        // for a Prefixado 2032 bond and its anual investment rate.
        val blockPattern = Pattern.compile(
            "\"nm\"\\s*:\\s*\"([^\"]*Prefixado[^\"]*2032[^\"]*)\"(.*?)\"anulInvstmtRate\"\\s*:\\s*([^,}\\s]+)",
            Pattern.CASE_INSENSITIVE or Pattern.DOTALL
        )
        val m = blockPattern.matcher(body)
        if (!m.find()) error("Tesouro Prefixado 2032 não encontrado no endpoint oficial.")
        val raw = m.group(3).replace("\"", "").replace(",", ".")
        val n = raw.toDouble()
        return if (n < 1.0) n * 100.0 else n
    }
}
