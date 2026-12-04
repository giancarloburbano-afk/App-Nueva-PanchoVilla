package com.example.app_nueva_panchovilla.data.remote

import com.example.app_nueva_panchovilla.model.ClimaResponse
import retrofit2.Response
import retrofit2.http.GET
import retrofit2.http.Query

interface ClimaApiService {

    // Coordenadas por defecto: Pereira, Colombia (puedes cambiarlas si deseas)
    @GET("v1/forecast")
    suspend fun obtenerClimaActual(
        @Query("latitude") latitud: Double = 4.8133,
        @Query("longitude") longitud: Double = -75.6961,
        @Query("current") current: String = "temperature_2m,rain,weather_code",
        @Query("timezone") timezone: String = "America/Bogota"
    ): Response<ClimaResponse>
}