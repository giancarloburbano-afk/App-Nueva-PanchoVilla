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
    val cedula: String = "",            // Clave de acceso del trabajador
    val celular: String = "",           // Contacto del trabajador
    val fotoPath: String = "",          // Foto de perfil opcional
    val minutosAcumulados: Int = 0      // Bolsa de tiempo (450 min = 7.5 horas = 1 día)
)