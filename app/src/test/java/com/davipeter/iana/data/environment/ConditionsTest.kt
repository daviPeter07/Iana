package com.davipeter.iana.data.environment

import com.davipeter.iana.assistant.AqiLevel
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test
import java.io.IOException
import java.time.Instant

class ConditionsTest {
    private val iqAir = """
        {"status":"success","data":{"city":"Manaus","state":"Amazonas","country":"Brazil",
         "current":{"pollution":{"ts":"2026-11-11T15:00:00.000Z","aqius":152,"mainus":"p2","aqicn":80,"maincn":"p2"},
                    "weather":{"ts":"2026-11-11T15:00:00.000Z","tp":33,"hu":60}}}}
    """.trimIndent()
    private val air = """{"current":{"time":"2026-11-11T11:00","us_aqi":57,"pm2_5":14.3}}"""
    private val weather = """{"current":{"time":"2026-11-11T11:00","temperature_2m":31.4}}"""

    @Test fun `le a resposta do IQAir`() {
        val c = ConditionsParser.iqAir(iqAir, "Manaus")
        assertEquals(152, c.aqi)
        assertEquals(33.0, c.temperatureC!!, 0.0)
        assertEquals("p2", c.mainPollutant)
        assertEquals("IQAir", c.source)
        assertEquals(Instant.parse("2026-11-11T15:00:00Z"), c.measuredAt)
    }

    @Test fun `le as respostas do Open-Meteo`() {
        val c = ConditionsParser.openMeteo(air, weather, "Manaus")
        assertEquals(57, c.aqi)
        assertEquals(14.3, c.pm25!!, 0.0)
        assertEquals(31.4, c.temperatureC!!, 0.0)
        assertEquals("Open-Meteo", c.source)
    }

    @Test fun `sem chave usa o Open-Meteo`() = runBlocking {
        val c = ManausConditions("") { url -> if ("air-quality" in url) air else weather }.current()
        assertEquals("Open-Meteo", c.source)
    }

    @Test fun `com chave usa o IQAir e cai no Open-Meteo se ele falhar`() = runBlocking {
        assertEquals("IQAir", ManausConditions("k") { url -> if ("airvisual" in url) iqAir else air }.current().source)
        val fallback = ManausConditions("k") { url ->
            when {
                "airvisual" in url -> throw IOException("fora do ar")
                "air-quality" in url -> air
                else -> weather
            }
        }
        assertEquals("Open-Meteo", fallback.current().source)
    }

    @Test fun `faixas do AQI iguais as do IQAir`() {
        assertEquals(AqiLevel.GOOD, AqiLevel.of(50))
        assertEquals(AqiLevel.MODERATE, AqiLevel.of(51))
        assertEquals(AqiLevel.SENSITIVE, AqiLevel.of(150))
        assertEquals(AqiLevel.UNHEALTHY, AqiLevel.of(151))
        assertEquals(AqiLevel.VERY_UNHEALTHY, AqiLevel.of(300))
        assertEquals(AqiLevel.HAZARDOUS, AqiLevel.of(301))
    }
}
