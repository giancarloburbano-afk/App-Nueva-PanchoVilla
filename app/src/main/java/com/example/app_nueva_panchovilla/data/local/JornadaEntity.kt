package com.example.app_nueva_panchovilla.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "jornadas",
    foreignKeys = [
        ForeignKey(
            entity = TrabajadorEntity::class,
            parentColumns = ["id"],
            childColumns = ["trabajadorId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["trabajadorId"])]
)
data class JornadaEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val trabajadorId: Int,
    val fecha: String,
    val horaEntrada: Int = 0,
    val horaSalida: Int = 0,
    val horasTrabajadas: Int = 0,
    val diaCompleto: Boolean = false,
    val horasExtra: Int = 0,
    val horasDebidas: Int = 0,
    val pagada: Boolean = false,
    val horaLlegadaMillis: Long? = null,
    val salidaDesayunoMillis: Long? = null,
    val regresoDesayunoMillis: Long? = null,
    val horaSalidaMillis: Long? = null,
    val minutosPermiso: Int = 0,
    val minutosEfectivos: Int = 0,
    // true cuando es una sesión de horas extra fuera de la jornada normal
    val esExtra: Boolean = false
)