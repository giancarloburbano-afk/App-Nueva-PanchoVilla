package com.example.app_nueva_panchovilla.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Pedido guardado en el celular. Cada pedido tiene su factura.
 * itemsIds guarda los sombreros comprados con el formato "idSombrero:cantidad,idSombrero:cantidad".
 */
@Entity(tableName = "pedidos")
data class PedidoEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val clienteNombre: String,
    val clienteDireccion: String,
    val clienteCiudad: String,
    val clienteCedula: String,
    val clienteCelular: String,
    val detalleSombreros: String,
    val cantidad: Int,
    val total: Double,
    val estado: String = "PENDIENTE",
    val fecha: String,
    val fotoEvidenciaPath: String = "",
    val itemsIds: String = ""
)