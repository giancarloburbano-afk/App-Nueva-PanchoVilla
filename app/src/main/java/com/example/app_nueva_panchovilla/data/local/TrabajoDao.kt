package com.example.app_nueva_panchovilla.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface TrabajoDao {

    // --- CRUD TRABAJADORES ---
    @Query("SELECT * FROM trabajadores ORDER BY nombre ASC")
    fun obtenerTrabajadores(): Flow<List<TrabajadorEntity>>

    @Query("SELECT * FROM trabajadores WHERE id = :id LIMIT 1")
    suspend fun obtenerTrabajadorPorId(id: Int): TrabajadorEntity?

    @Query("SELECT * FROM trabajadores WHERE cedula = :cedula LIMIT 1")
    suspend fun obtenerTrabajadorPorCedula(cedula: String): TrabajadorEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertarTrabajador(trabajador: TrabajadorEntity)

    @Update
    suspend fun actualizarTrabajador(trabajador: TrabajadorEntity)

    @Delete
    suspend fun eliminarTrabajador(trabajador: TrabajadorEntity)

    // --- CRUD JORNADAS ---
    @Query("SELECT * FROM jornadas ORDER BY id DESC")
    fun obtenerJornadas(): Flow<List<JornadaEntity>>

    @Query("SELECT * FROM jornadas WHERE id = :id LIMIT 1")
    suspend fun obtenerJornadaPorId(id: Int): JornadaEntity?

    // Jornada normal del día (no incluye las sesiones de horas extra)
    @Query("SELECT * FROM jornadas WHERE trabajadorId = :trabajadorId AND fecha = :fecha AND esExtra = 0 LIMIT 1")
    suspend fun obtenerJornadaDelDia(trabajadorId: Int, fecha: String): JornadaEntity?

    // Sesión de horas extra que todavía no se ha cerrado
    @Query("SELECT * FROM jornadas WHERE trabajadorId = :trabajadorId AND esExtra = 1 AND horaSalidaMillis IS NULL LIMIT 1")
    suspend fun obtenerJornadaExtraActiva(trabajadorId: Int): JornadaEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertarJornada(jornada: JornadaEntity)

    @Update
    suspend fun actualizarJornada(jornada: JornadaEntity)

    @Delete
    suspend fun eliminarJornada(jornada: JornadaEntity)

    // Se usa al pagar la nómina: los turnos pagados salen del historial
    @Query("DELETE FROM jornadas WHERE trabajadorId = :trabajadorId")
    suspend fun eliminarJornadasDeTrabajador(trabajadorId: Int)

    // --- CRUD GASTOS (EGRESOS) ---
    @Query("SELECT * FROM gastos ORDER BY id DESC")
    fun obtenerGastos(): Flow<List<GastoEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertarGasto(gasto: GastoEntity)

    @Delete
    suspend fun eliminarGasto(gasto: GastoEntity)

    // --- CRUD PERMISOS ---
    @Query("SELECT * FROM permisos ORDER BY id DESC")
    fun obtenerPermisos(): Flow<List<PermisoEntity>>

    @Query("SELECT * FROM permisos WHERE trabajadorId = :trabajadorId AND horaRegresoMillis IS NULL LIMIT 1")
    suspend fun obtenerPermisoActivo(trabajadorId: Int): PermisoEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertarPermiso(permiso: PermisoEntity)

    @Update
    suspend fun actualizarPermiso(permiso: PermisoEntity)

    // --- CRUD REPORTES DE PAGO (NÓMINA CON FIRMA) ---
    @Query("SELECT * FROM reportes_pago ORDER BY id DESC")
    fun obtenerReportesPago(): Flow<List<ReportePagoEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertarReportePago(reporte: ReportePagoEntity)

    // --- PRÉSTAMOS Y DEUDAS CON TRABAJADORES ---
    @Query("SELECT * FROM prestamos ORDER BY id DESC")
    fun obtenerPrestamos(): Flow<List<PrestamoEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertarPrestamo(prestamo: PrestamoEntity)

    @Update
    suspend fun actualizarPrestamo(prestamo: PrestamoEntity)

    @Delete
    suspend fun eliminarPrestamo(prestamo: PrestamoEntity)

    // --- PEDIDOS (se conectan en la Fase 3) ---
    @Query("SELECT * FROM pedidos ORDER BY id DESC")
    fun obtenerPedidos(): Flow<List<PedidoEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertarPedido(pedido: PedidoEntity): Long

    @Update
    suspend fun actualizarPedido(pedido: PedidoEntity)

    @Delete
    suspend fun eliminarPedido(pedido: PedidoEntity)
}