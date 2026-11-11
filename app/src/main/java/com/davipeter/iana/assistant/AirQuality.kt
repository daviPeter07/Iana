package com.davipeter.iana.assistant

/**
 * Faixas do índice de qualidade do ar (AQI dos EUA), as mesmas que o IQAir mostra no site.
 * [color] é a cor que o IQAir usa para cada faixa.
 */
enum class AqiLevel(val label: String, val color: Long, val advice: String) {
    GOOD("Bom", 0xFFA8E05F, "Ar limpo. Pode abrir as janelas."),
    MODERATE("Moderado", 0xFFFDD64B, "Aceitável. Quem é sensível deve pegar leve ao ar livre."),
    SENSITIVE("Insalubre para grupos sensíveis", 0xFFFF9B57, "Grupos sensíveis devem evitar esforço ao ar livre."),
    UNHEALTHY("Insalubre", 0xFFFE6A69, "Evite atividades ao ar livre e feche as janelas."),
    VERY_UNHEALTHY("Muito insalubre", 0xFFA97ABC, "Se sair, use máscara PFF2. Mantenha as janelas fechadas."),
    HAZARDOUS("Perigoso", 0xFFA87383, "Fique em ambiente fechado e use purificador se tiver."),
    ;

    companion object {
        fun of(aqi: Int): AqiLevel = when {
            aqi <= 50 -> GOOD
            aqi <= 100 -> MODERATE
            aqi <= 150 -> SENSITIVE
            aqi <= 200 -> UNHEALTHY
            aqi <= 300 -> VERY_UNHEALTHY
            else -> HAZARDOUS
        }
    }
}

/** Nome em português do poluente principal, a partir dos códigos do IQAir ("p2", "o3"...). */
object Pollutants {
    fun name(code: String?): String? = when (code?.lowercase()) {
        "p2", "pm25", "pm2_5" -> "PM2.5 (fumaça e fuligem)"
        "p1", "pm10" -> "PM10 (poeira)"
        "o3" -> "ozônio"
        "n2", "no2" -> "dióxido de nitrogênio"
        "s2", "so2" -> "dióxido de enxofre"
        "co" -> "monóxido de carbono"
        else -> null
    }
}
