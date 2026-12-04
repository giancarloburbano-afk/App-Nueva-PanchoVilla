package com.example.app_nueva_panchovilla.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "gastos")
data class GastoEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val concepto: String,
    val monto: Double,
    val fecha: String,
    val fotoReciboPath: String = ""
)