package com.davipeter.iana.data.environment

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

/**
 * Temperatura e qualidade do ar de Manaus.
 *
 * Fonte principal: IQAir (os mesmos números do site iqair.com), que precisa de uma chave grátis
 * ([iqAirKey]). Sem chave, ou se o IQAir falhar, usa o Open-Meteo (grátis, sem cadastro).
 * [get] é injetável para os testes não precisarem de internet.
 */
class ManausConditions(
    private val iqAirKey: String,
    private val get: (String) -> String = ::httpGet,
) : ConditionsSource {

    override suspend fun current(): CityConditions = withContext(Dispatchers.IO) {
        if (iqAirKey.isNotBlank()) {
            try {
                return@withContext ConditionsParser.iqAir(get(IQAIR_URL + iqAirKey), CITY)
            } catch (e: Exception) {
                // IQAir fora do ar ou chave inválida: segue para o Open-Meteo.
            }
        }
        val air = get(OPEN_METEO_AIR)
        val weather = runCatching { get(OPEN_METEO_WEATHER) }.getOrNull()
        try {
            ConditionsParser.openMeteo(air, weather, CITY)
        } catch (e: Exception) {
            throw IOException("Resposta inesperada do Open-Meteo", e)
        }
    }

    companion object {
        const val CITY = "Manaus"
        private const val LAT = "-3.1190"
        private const val LON = "-60.0217"
        private const val IQAIR_URL = "https://api.airvisual.com/v2/city?city=Manaus&state=Amazonas&country=Brazil&key="
        private const val OPEN_METEO_AIR =
            "https://air-quality-api.open-meteo.com/v1/air-quality?latitude=$LAT&longitude=$LON&current=us_aqi,pm2_5&timezone=America%2FManaus"
        private const val OPEN_METEO_WEATHER =
            "https://api.open-meteo.com/v1/forecast?latitude=$LAT&longitude=$LON&current=temperature_2m&timezone=America%2FManaus"

        private fun httpGet(url: String): String {
            val conn = URL(url).openConnection() as HttpURLConnection
            try {
                conn.connectTimeout = 10_000
                conn.readTimeout = 15_000
                conn.setRequestProperty("User-Agent", "Iana/0.4 (Android)")
                val code = conn.responseCode
                if (code !in 200..299) throw IOException("HTTP $code em ${url.substringBefore('?')}")
                return conn.inputStream.bufferedReader().use { it.readText() }
            } finally {
                conn.disconnect()
            }
        }
    }
}
