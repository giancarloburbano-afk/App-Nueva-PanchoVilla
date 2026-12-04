package com.example.app_nueva_panchovilla.data.repository

import com.example.app_nueva_panchovilla.data.remote.PedidoApiService
import com.example.app_nueva_panchovilla.data.remote.RetrofitClient
import com.example.app_nueva_panchovilla.model.Pedido
import kotlinx.coroutines.CancellationException
import retrofit2.Response
import java.io.IOException
import java.net.UnknownHostException

class PedidoRepository(
    private val api: PedidoApiService = RetrofitClient.pedidoApi
) {

    /** Traduce el código HTTP a un mensaje claro para el usuario. */
    private fun descripcionHttp(codigo: Int, mensaje: String): String = when (codigo) {
        404 -> "Error HTTP 404: no se encontró el recurso en MockAPI. Revisa la URL base y que exista el recurso \"pedidos\""
        429 -> "Error HTTP 429: demasiadas solicitudes a MockAPI. Espera unos segundos e inténtalo de nuevo"
        in 500..599 -> "Error HTTP $codigo: falla en el servidor de MockAPI"
        else -> "Error HTTP $codigo: $mensaje"
    }

    private fun descripcionExcepcion(e: Exception): String = when (e) {
        is UnknownHostException -> "Sin conexión a internet o no se encontró el servidor"
        is IOException -> "No se pudo conectar con el servidor. Revisa tu conexión"
        else -> e.message ?: "Error inesperado"
    }

    suspend fun obtenerPedidos(): Result<List<Pedido>> {
        return try {
            val response = api.obtenerPedidos()
            if (response.isSuccessful) {
                Result.success(response.body() ?: emptyList())
            } else {
                Result.failure(Exception(descripcionHttp(response.code(), response.message())))
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(Exception(descripcionExcepcion(e)))
        }
    }

    suspend fun crearPedido(pedido: Pedido): Result<Pedido> {
        return try {
            val response: Response<Pedido> = api.crearPedido(pedido)
            val cuerpo = response.body()
            if (response.isSuccessful && cuerpo != null) {
                Result.success(cuerpo)
            } else if (response.isSuccessful) {
                Result.failure(Exception("Respuesta vacía del servidor"))
            } else {
                Result.failure(Exception(descripcionHttp(response.code(), response.message())))
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(Exception(descripcionExcepcion(e)))
        }
    }

    suspend fun actualizarPedido(id: String, pedido: Pedido): Result<Pedido> {
        return try {
            val response: Response<Pedido> = api.actualizarPedido(id, pedido)
            val cuerpo = response.body()
            if (response.isSuccessful && cuerpo != null) {
                Result.success(cuerpo)
            } else if (response.isSuccessful) {
                Result.failure(Exception("Respuesta vacía del servidor"))
            } else {
                Result.failure(Exception(descripcionHttp(response.code(), response.message())))
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(Exception(descripcionExcepcion(e)))
        }
    }

    suspend fun eliminarPedido(id: String): Result<Unit> {
        return try {
            val response = api.eliminarPedido(id)
            if (response.isSuccessful) {
                Result.success(Unit)
            } else {
                Result.failure(Exception(descripcionHttp(response.code(), response.message())))
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(Exception(descripcionExcepcion(e)))
        }
    }
}