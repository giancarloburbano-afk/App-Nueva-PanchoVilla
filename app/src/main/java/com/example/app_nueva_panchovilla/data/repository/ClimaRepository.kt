package com.example.app_nueva_panchovilla.data.repository

import com.example.app_nueva_panchovilla.data.remote.ClimaApiService
import com.example.app_nueva_panchovilla.model.ClimaActual

class ClimaRepository(private val api: ClimaApiService) {

    suspend fun obtenerClimaActual(): Result<ClimaActual> = try {
        val response = api.obtenerClimaActual()
        val clima = response.body()?.current
        if (response.isSuccessful && clima != null) {
            Result.success(clima)
        } else {
            Result.failure(Exception("No se pudo obtener el clima (${response.code()})"))
        }
    } catch (e: Exception) {
        Result.failure(e)
    }
}