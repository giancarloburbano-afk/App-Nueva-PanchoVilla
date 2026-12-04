package com.example.app_nueva_panchovilla.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "reportes_pago")
data class ReportePagoEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val trabajadorId: Int,
    val trabajadorNombre: String,
    val fechaPago: String,
    val diasPagados: Int,
    val minutosSueltosPagados: Int = 0,
    val montoPagado: Double,
    val metodoPago: String = "EFECTIVO",
    val firmaPath: String = ""
)