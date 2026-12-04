package com.example.app_nueva_panchovilla.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "trabajadores")
data class TrabajadorEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,
    val nombre: String,
    val cargo: String,
    val pagoPorDia: Double,
    val pagoPorHora: Double = 0.0,
    val cedula: String = "",
    val celular: String = "",
    val fotoPath: String = "",
    val minutosAcumulados: Int = 0
)