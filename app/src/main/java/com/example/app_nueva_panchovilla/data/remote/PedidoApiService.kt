package com.example.app_nueva_panchovilla.data.remote

import com.example.app_nueva_panchovilla.model.Pedido
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path

interface PedidoApiService {

    @GET("pedidos")
    suspend fun obtenerPedidos(): Response<List<Pedido>>

    @POST("pedidos")
    suspend fun crearPedido(@Body pedido: Pedido): Response<Pedido>

    @PUT("pedidos/{id}")
    suspend fun actualizarPedido(
        @Path("id") id: String,
        @Body pedido: Pedido
    ): Response<Pedido>

    @DELETE("pedidos/{id}")
    suspend fun eliminarPedido(@Path("id") id: String): Response<Unit>
}