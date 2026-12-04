package com.example.app_nueva_panchovilla.model

data class Pedido(
    val id: String? = null,
    val clienteNombre: String,
    val clienteDireccion: String,
    val clienteCiudad: String,
    val clienteCedula: String,
    val clienteCelular: String,
    val detalleSombreros: String,
    val cantidad: Int,
    val total: Double,
    val estado: String = "PENDIENTE", // "PENDIENTE" o "ENVIADO"
    val fecha: String,
    val fotoEvidenciaPath: String = ""
)