package br.com.monitor.prefixado2032

import android.util.Log
import java.net.HttpURLConnection
import java.net.URL
import java.util.regex.Pattern

object TesouroRepository {

    private const val TAG = "TesouroRepository"

    private const val URL_JSON =
        "https://www.tesourodireto.com.br/json/br/com/b3/tesourodireto/service/api/treasurybondsinfo.json"

    /**
     * Busca a taxa do Tesouro Prefixado 2032.
     *
     * IMPORTANTE:
     * Esta função nunca deve derrubar o aplicativo.
     * Se o servidor estiver indisponível, retornar erro HTTP
     * ou o formato do JSON mudar, retorna 0.0.
     */
    fun fetchPrefixado2032Rate(): Double {

        var connection: HttpURLConnection? = null

        return try {

            connection =
                (URL(URL_JSON).openConnection() as HttpURLConnection).apply {
                    requestMethod = "GET"
                    connectTimeout = 15000
                    readTimeout = 15000
                    useCaches = false

                    setRequestProperty(
                        "Cache-Control",
                        "no-cache"
                    )

                    setRequestProperty(
                        "User-Agent",
                        "Mozilla/5.0 (Android)"
                    )

                    setRequestProperty(
                        "Accept",
                        "application/json"
                    )
                }

            val responseCode = connection.responseCode

            Log.d(
                TAG,
                "Resposta HTTP do Tesouro Direto: $responseCode"
            )

            // Se o servidor respondeu erro, não tentar inputStream.
            if (responseCode !in 200..299) {

                Log.e(
                    TAG,
                    "Tesouro Direto retornou HTTP $responseCode"
                )

                return 0.0
            }

            val body = connection.inputStream
                .bufferedReader()
                .use { it.readText() }

            Log.d(
                TAG,
                "JSON recebido. Tamanho: ${body.length}"
            )

            parseRate(body)

        } catch (e: Exception) {

            Log.e(
                TAG,
                "Não foi possível obter a taxa do Prefixado 2032",
                e
            )

            // NUNCA deixar a exceção derrubar o aplicativo.
            0.0

        } finally {

            connection?.disconnect()
        }
    }

    /**
     * Procura o Tesouro Prefixado 2032 no JSON.
     *
     * O formato da API pode mudar.
     * Por isso existem algumas tentativas de localização.
     */
    private fun parseRate(body: String): Double {

        try {

            /*
             * Tentativa 1:
             * Prefixado 2032 ... anualInvestRatePu
             */
            val pattern1 = Pattern.compile(
                "\"[^\"]*Prefixado[^\"]*2032[^\"]*\".*?\"anualInvestRatePu\"\\s*:\\s*([\\d,.]+)",
                Pattern.CASE_INSENSITIVE or Pattern.DOTALL
            )

            val matcher1 = pattern1.matcher(body)

            if (matcher1.find()) {

                val rate = parseNumber(matcher1.group(1))

                if (rate != null) {

                    Log.d(
                        TAG,
                        "Prefixado 2032 encontrado: $rate%"
                    )

                    return rate
                }
            }

            /*
             * Tentativa 2:
             * Prefixado 2032 ... anulInvstmtRate
             */
            val pattern2 = Pattern.compile(
                "\"[^\"]*Prefixado[^\"]*2032[^\"]*\".*?\"anulInvstmtRate\"\\s*:\\s*([\\d,.]+)",
                Pattern.CASE_INSENSITIVE or Pattern.DOTALL
            )

            val matcher2 = pattern2.matcher(body)

            if (matcher2.find()) {

                val rate = parseNumber(matcher2.group(1))

                if (rate != null) {

                    Log.d(
                        TAG,
                        "Prefixado 2032 encontrado: $rate%"
                    )

                    return rate
                }
            }

            /*
             * Tentativa 3:
             * Procurar o título e uma taxa próxima.
             */
            val pattern3 = Pattern.compile(
                "Prefixado[^}]{0,300}2032[^}]{0,1000}(?:anualInvestRatePu|anulInvstmtRate)[^:]*:\\s*([\\d,.]+)",
                Pattern.CASE_INSENSITIVE or Pattern.DOTALL
            )

            val matcher3 = pattern3.matcher(body)

            if (matcher3.find()) {

                val rate = parseNumber(matcher3.group(1))

                if (rate != null) {

                    Log.d(
                        TAG,
                        "Prefixado 2032 encontrado por busca ampla: $rate%"
                    )

                    return rate
                }
            }

            Log.e(
                TAG,
                "Prefixado 2032 não encontrado no JSON."
            )

            return 0.0

        } catch (e: Exception) {

            Log.e(
                TAG,
                "Erro ao interpretar JSON do Tesouro Direto",
                e
            )

            return 0.0
        }
    }

    /**
     * Converte números nos formatos:
     *
     * 12.34
     * 12,34
     * "12.34"
     * "12,34"
     */
    private fun parseNumber(value: String?): Double? {

        if (value == null) {
            return null
        }

        return try {

            val cleaned = value
                .replace("\"", "")
                .trim()

            if (cleaned.contains(",") && cleaned.contains(".")) {

                // Ex.: 12.345,67
                cleaned
                    .replace(".", "")
                    .replace(",", ".")
                    .toDoubleOrNull()

            } else if (cleaned.contains(",")) {

                // Ex.: 12,34
                cleaned
                    .replace(",", ".")
                    .toDoubleOrNull()

            } else {

                // Ex.: 12.34
                cleaned.toDoubleOrNull()
            }

        } catch (e: Exception) {

            Log.e(
                TAG,
                "Erro convertendo taxa: $value",
                e
            )

            null
        }
    }
}
