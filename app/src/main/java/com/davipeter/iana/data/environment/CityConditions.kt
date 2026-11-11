package com.davipeter.iana.data.environment

import org.json.JSONObject
import java.time.Instant

/** Condições atuais da cidade: temperatura e qualidade do ar. */
data class CityConditions(
    val city: String,
    val temperatureC: Double?,
    /** Índice de qualidade do ar (AQI dos EUA, o mesmo número do IQAir). */
    val aqi: Int?,
    /** Código do poluente principal ("p2" = PM2.5, a fumaça). */
    val mainPollutant: String?,
    /** Concentração de PM2.5 em µg/m³, quando a fonte informa. */
    val pm25: Double?,
    /** De onde veio o dado: "IQAir" ou "Open-Meteo". */
    val source: String,
    val measuredAt: Instant?,
)

interface ConditionsSource {
    /** Lança [java.io.IOException] se nenhuma fonte responder. */
    suspend fun current(): CityConditions
}

/** Lê as respostas das APIs. Separado da rede para poder testar. */
object ConditionsParser {

    /** Resposta de GET api.airvisual.com/v2/city (IQAir). */
    fun iqAir(json: String, city: String): CityConditions {
        val root = JSONObject(json)
        require(root.optString("status") == "success") { "IQAir respondeu: ${root.optString("data")}" }
        val current = root.getJSONObject("data").getJSONObject("current")
        val pollution = current.optJSONObject("pollution")
        val weather = current.optJSONObject("weather")
        return CityConditions(
            city = city,
            temperatureC = weather?.doubleOrNull("tp"),
            aqi = pollution?.doubleOrNull("aqius")?.toInt(),
            mainPollutant = pollution?.optString("mainus")?.takeIf { it.isNotEmpty() },
            pm25 = null, // o plano grátis do IQAir não informa a concentração
            source = "IQAir",
            measuredAt = pollution?.optString("ts")?.let { runCatching { Instant.parse(it) }.getOrNull() },
        )
    }

    /** Respostas do Open-Meteo: air-quality (us_aqi, pm2_5) e forecast (temperature_2m). */
    fun openMeteo(airJson: String, weatherJson: String?, city: String): CityConditions {
        val air = JSONObject(airJson).getJSONObject("current")
        val temp = weatherJson?.let { JSONObject(it).optJSONObject("current")?.doubleOrNull("temperature_2m") }
        return CityConditions(
            city = city,
            temperatureC = temp,
            aqi = air.doubleOrNull("us_aqi")?.toInt(),
            mainPollutant = null,
            pm25 = air.doubleOrNull("pm2_5"),
            source = "Open-Meteo",
            measuredAt = null,
        )
    }

    private fun JSONObject.doubleOrNull(key: String): Double? =
        if (has(key) && !isNull(key)) optDouble(key).takeIf { !it.isNaN() } else null
}
