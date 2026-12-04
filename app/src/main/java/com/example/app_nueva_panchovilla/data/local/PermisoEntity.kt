package com.example.app_nueva_panchovilla.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "permisos")
data class PermisoEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val trabajadorId: Int,
    val fecha: String,
    val motivo: String,
    val horaSalidaMillis: Long,
    val horaRegresoMillis: Long? = null,
    // true cuando el permiso se pidió durante una sesión de horas extra
    val enExtra: Boolean = false
)