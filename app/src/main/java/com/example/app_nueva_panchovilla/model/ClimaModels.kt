package com.example.app_nueva_panchovilla.model

import com.google.gson.annotations.SerializedName

data class ClimaResponse(
    @SerializedName("current")
    val current: ClimaActual
)

data class ClimaActual(
    @SerializedName("temperature_2m")
    val temperatura: Double,
    @SerializedName("rain")
    val lluvia: Double,
    @SerializedName("weather_code")
    val codigoClima: Int
) {
    val hayLluvia: Boolean
        get() = lluvia > 0.0 || codigoClima in listOf(51, 53, 55, 61, 63, 65, 80, 81, 82, 95, 96, 99)

    val mensajeOperativo: String
        get() = if (hayLluvia) {
            "Alerta de lluvia: entra los sombreros que estén secándose y protege los envíos."
        } else {
            "Buen clima: ideal para sacar los sombreros al sol a secar y despachar pedidos."
        }
}