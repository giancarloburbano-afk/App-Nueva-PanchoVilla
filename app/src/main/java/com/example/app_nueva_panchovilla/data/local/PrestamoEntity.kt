package com.example.app_nueva_panchovilla.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Préstamo o deuda con un trabajador.
 * tipo = "PRESTAMO" (le prestamos plata al trabajador) o "DEUDA" (le debemos al trabajador).
 * No lleva llave foránea para no perder el registro si se elimina al trabajador.
 */
@Entity(tableName = "prestamos")
data class PrestamoEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val trabajadorId: Int,
    val trabajadorNombre: String,
    val tipo: String,
    val monto: Double,
    val motivo: String,
    val fecha: String,
    val saldada: Boolean = false
)