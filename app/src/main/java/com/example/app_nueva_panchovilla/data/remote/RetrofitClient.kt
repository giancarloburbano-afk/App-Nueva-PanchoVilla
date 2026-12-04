package com.example.app_nueva_panchovilla.data.remote

import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

object RetrofitClient {

    private const val BASE_URL_MOCKAPI = "https://6b121ba6346a7b14ea74a66a.mockapi.io/api/v1/"

    private const val BASE_URL_CLIMA = "https://api.open-meteo.com/"

    val pedidoApi: PedidoApiService by lazy {
        Retrofit.Builder()
            .baseUrl(BASE_URL_MOCKAPI)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(PedidoApiService::class.java)
    }

    val climaApi: ClimaApiService by lazy {
        Retrofit.Builder()
            .baseUrl(BASE_URL_CLIMA)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(ClimaApiService::class.java)
    }
}