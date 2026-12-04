package com.example.app_nueva_panchovilla.data.repository

import com.example.app_nueva_panchovilla.data.local.GastoEntity
import com.example.app_nueva_panchovilla.data.local.JornadaEntity
import com.example.app_nueva_panchovilla.data.local.PedidoEntity
import com.example.app_nueva_panchovilla.data.local.PermisoEntity
import com.example.app_nueva_panchovilla.data.local.PrestamoEntity
import com.example.app_nueva_panchovilla.data.local.ReportePagoEntity
import com.example.app_nueva_panchovilla.data.local.TrabajadorEntity
import com.example.app_nueva_panchovilla.data.local.TrabajoDao
import com.example.app_nueva_panchovilla.model.CLAVE_JEFE
import com.example.app_nueva_panchovilla.model.DESCANSO_MINUTOS
import com.example.app_nueva_panchovilla.model.Gasto
import com.example.app_nueva_panchovilla.model.Jornada
import com.example.app_nueva_panchovilla.model.MINUTOS_POR_DIA
import com.example.app_nueva_panchovilla.model.Marcacion
import com.example.app_nueva_panchovilla.model.MetodoPago
import com.example.app_nueva_panchovilla.model.Pedido
import com.example.app_nueva_panchovilla.model.Permiso
import com.example.app_nueva_panchovilla.model.Prestamo
import com.example.app_nueva_panchovilla.model.ReportePago
import com.example.app_nueva_panchovilla.model.TipoPrestamo
import com.example.app_nueva_panchovilla.model.Trabajador
import com.example.app_nueva_panchovilla.model.calcularMinutosEfectivos
import com.example.app_nueva_panchovilla.model.siguienteMarcacion
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.roundToLong

/** Fecha de hoy en formato yyyy-MM-dd. */
fun fechaHoy(): String =
    SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())

private fun horaDelDia(millis: Long): Int =
    Calendar.getInstance().apply { timeInMillis = millis }.get(Calendar.HOUR_OF_DAY)

/** Minutos de un turno manual: (salida - entrada) en horas, menos el descanso. */
private fun minutosTurnoManual(horaEntrada: Int, horaSalida: Int): Int =
    ((horaSalida - horaEntrada) * 60 - DESCANSO_MINUTOS).coerceAtLeast(0)

// ---------------------------------------------------------------
// Mapeos Entity <-> Modelo de dominio
// ---------------------------------------------------------------
private fun TrabajadorEntity.toDomain() = Trabajador(
    id = id, nombre = nombre, cargo = cargo, pagoPorDia = pagoPorDia,
    cedula = cedula, celular = celular, fotoPath = fotoPath,
    minutosAcumulados = minutosAcumulados
)

private fun Trabajador.toEntity() = TrabajadorEntity(
    id = id, nombre = nombre, cargo = cargo, pagoPorDia = pagoPorDia,
    cedula = cedula, celular = celular, fotoPath = fotoPath,
    minutosAcumulados = minutosAcumulados
)

private fun JornadaEntity.toDomain(nombreTrabajador: String = "") = Jornada(
    id = id, trabajadorId = trabajadorId, nombreTrabajador = nombreTrabajador,
    fecha = fecha, horaEntrada = horaEntrada, horaSalida = horaSalida,
    horasTrabajadas = horasTrabajadas, diaCompleto = diaCompleto,
    horasExtra = horasExtra, horasDebidas = horasDebidas, pagada = pagada,
    horaLlegadaMillis = horaLlegadaMillis,
    salidaDesayunoMillis = salidaDesayunoMillis,
    regresoDesayunoMillis = regresoDesayunoMillis,
    horaSalidaMillis = horaSalidaMillis,
    minutosPermiso = minutosPermiso, minutosEfectivos = minutosEfectivos,
    esExtra = esExtra
)

private fun Jornada.toEntity() = JornadaEntity(
    id = id, trabajadorId = trabajadorId, fecha = fecha,
    horaEntrada = horaEntrada, horaSalida = horaSalida,
    horasTrabajadas = horasTrabajadas, diaCompleto = diaCompleto,
    horasExtra = horasExtra, horasDebidas = horasDebidas, pagada = pagada,
    horaLlegadaMillis = horaLlegadaMillis,
    salidaDesayunoMillis = salidaDesayunoMillis,
    regresoDesayunoMillis = regresoDesayunoMillis,
    horaSalidaMillis = horaSalidaMillis,
    minutosPermiso = minutosPermiso, minutosEfectivos = minutosEfectivos,
    esExtra = esExtra
)

private fun PermisoEntity.toDomain() = Permiso(
    id = id, trabajadorId = trabajadorId, fecha = fecha, motivo = motivo,
    horaSalidaMillis = horaSalidaMillis, horaRegresoMillis = horaRegresoMillis,
    enExtra = enExtra
)

private fun GastoEntity.toDomain() = Gasto(
    id = id, concepto = concepto, monto = monto, fecha = fecha,
    fotoReciboPath = fotoReciboPath
)

private fun Gasto.toEntity() = GastoEntity(
    id = id, concepto = concepto, monto = monto, fecha = fecha,
    fotoReciboPath = fotoReciboPath
)

private fun ReportePagoEntity.toDomain() = ReportePago(
    id = id, trabajadorId = trabajadorId, trabajadorNombre = trabajadorNombre,
    fechaPago = fechaPago, diasPagados = diasPagados,
    minutosSueltosPagados = minutosSueltosPagados,
    montoPagado = montoPagado,
    metodoPago = MetodoPago.entries.firstOrNull { it.name == metodoPago } ?: MetodoPago.EFECTIVO,
    firmaPath = firmaPath
)

private fun PrestamoEntity.toDomain() = Prestamo(
    id = id, trabajadorId = trabajadorId, trabajadorNombre = trabajadorNombre,
    tipo = TipoPrestamo.entries.firstOrNull { it.name == tipo } ?: TipoPrestamo.PRESTAMO,
    monto = monto, motivo = motivo, fecha = fecha, saldada = saldada
)

private fun Prestamo.toEntity() = PrestamoEntity(
    id = id, trabajadorId = trabajadorId, trabajadorNombre = trabajadorNombre,
    tipo = tipo.name, monto = monto, motivo = motivo, fecha = fecha, saldada = saldada
)

private fun PedidoEntity.toDomain() = Pedido(
    id = id.toString(),
    clienteNombre = clienteNombre,
    clienteDireccion = clienteDireccion,
    clienteCiudad = clienteCiudad,
    clienteCedula = clienteCedula,
    clienteCelular = clienteCelular,
    detalleSombreros = detalleSombreros,
    cantidad = cantidad,
    total = total,
    estado = estado,
    fecha = fecha,
    fotoEvidenciaPath = fotoEvidenciaPath
)

private fun Pedido.toEntity(itemsIds: String = "") = PedidoEntity(
    id = id?.toIntOrNull() ?: 0,
    clienteNombre = clienteNombre,
    clienteDireccion = clienteDireccion,
    clienteCiudad = clienteCiudad,
    clienteCedula = clienteCedula,
    clienteCelular = clienteCelular,
    detalleSombreros = detalleSombreros,
    cantidad = cantidad,
    total = total,
    estado = estado,
    fecha = fecha,
    fotoEvidenciaPath = fotoEvidenciaPath,
    itemsIds = itemsIds
)

// ---------------------------------------------------------------
// Repositorio
// ---------------------------------------------------------------
class TrabajoRepository(private val dao: TrabajoDao) {

    // ----- Flujos de datos -----
    val trabajadores: Flow<List<Trabajador>> =
        dao.obtenerTrabajadores().map { lista -> lista.map { it.toDomain() } }

    val jornadas: Flow<List<Jornada>> =
        combine(dao.obtenerJornadas(), dao.obtenerTrabajadores()) { js, ts ->
            val nombres = ts.associate { it.id to it.nombre }
            js.map { it.toDomain(nombres[it.trabajadorId] ?: "") }
        }

    val permisos: Flow<List<Permiso>> =
        dao.obtenerPermisos().map { lista -> lista.map { it.toDomain() } }

    val gastos: Flow<List<Gasto>> =
        dao.obtenerGastos().map { lista -> lista.map { it.toDomain() } }

    val reportesPago: Flow<List<ReportePago>> =
        dao.obtenerReportesPago().map { lista -> lista.map { it.toDomain() } }

    val prestamos: Flow<List<Prestamo>> =
        dao.obtenerPrestamos().map { lista -> lista.map { it.toDomain() } }

    val pedidos: Flow<List<Pedido>> =
        dao.obtenerPedidos().map { lista -> lista.map { it.toDomain() } }

    // ----- Autenticación -----
    fun esClaveJefe(clave: String): Boolean = clave == CLAVE_JEFE

    suspend fun buscarTrabajadorPorCedula(cedula: String): Trabajador? =
        dao.obtenerTrabajadorPorCedula(cedula.trim())?.toDomain()

    // ----- Bolsa de minutos -----
    private suspend fun sumarMinutos(trabajadorId: Int, minutos: Int) {
        if (minutos == 0) return
        val trabajador = dao.obtenerTrabajadorPorId(trabajadorId) ?: return
        dao.actualizarTrabajador(
            trabajador.copy(
                minutosAcumulados = (trabajador.minutosAcumulados + minutos).coerceAtLeast(0)
            )
        )
    }

    // ----- Trabajadores (CRUD) -----
    suspend fun agregarTrabajador(trabajador: Trabajador): Result<Unit> {
        return try {
            if (trabajador.cedula.isNotBlank() &&
                dao.obtenerTrabajadorPorCedula(trabajador.cedula.trim()) != null
            ) {
                Result.failure(Exception("Ya existe un trabajador con esa cédula"))
            } else {
                dao.insertarTrabajador(trabajador.copy(cedula = trabajador.cedula.trim()).toEntity())
                Result.success(Unit)
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun actualizarTrabajador(trabajador: Trabajador) {
        dao.actualizarTrabajador(trabajador.toEntity())
    }

    suspend fun eliminarTrabajador(trabajador: Trabajador) {
        dao.eliminarTrabajador(trabajador.toEntity())
    }

    // Botón de prueba: se elimina en la Fase 5
    suspend fun sumarMinutosPrueba(trabajadorId: Int, minutos: Int = MINUTOS_POR_DIA) {
        sumarMinutos(trabajadorId, minutos)
    }

    // ----- Jornadas manuales (las suma a la bolsa del trabajador) -----
    suspend fun registrarJornada(jornada: Jornada) {
        if (jornada.horaLlegadaMillis != null) {
            dao.insertarJornada(jornada.toEntity())
            return
        }
        val efectivos = minutosTurnoManual(jornada.horaEntrada, jornada.horaSalida)
        dao.insertarJornada(jornada.copy(minutosEfectivos = efectivos).toEntity())
        sumarMinutos(jornada.trabajadorId, efectivos)
    }

    suspend fun actualizarJornada(jornada: Jornada) {
        if (jornada.horaLlegadaMillis != null) {
            dao.actualizarJornada(jornada.toEntity())
            return
        }
        val anterior = dao.obtenerJornadaPorId(jornada.id)
        val nuevos = minutosTurnoManual(jornada.horaEntrada, jornada.horaSalida)
        dao.actualizarJornada(jornada.copy(minutosEfectivos = nuevos).toEntity())

        if (anterior != null) {
            if (anterior.trabajadorId == jornada.trabajadorId) {
                sumarMinutos(jornada.trabajadorId, nuevos - anterior.minutosEfectivos)
            } else {
                sumarMinutos(anterior.trabajadorId, -anterior.minutosEfectivos)
                sumarMinutos(jornada.trabajadorId, nuevos)
            }
        }
    }

    suspend fun cambiarEstadoPago(jornada: Jornada) {
        dao.actualizarJornada(jornada.copy(pagada = !jornada.pagada).toEntity())
    }

    suspend fun eliminarJornada(jornada: Jornada) {
        dao.eliminarJornada(jornada.toEntity())
        sumarMinutos(jornada.trabajadorId, -jornada.minutosEfectivos)
    }

    // ----- Las 4 marcaciones diarias -----
    suspend fun marcarSiguiente(trabajadorId: Int): Result<Marcacion> {
        return try {
            if (dao.obtenerJornadaExtraActiva(trabajadorId) != null) {
                return Result.failure(
                    Exception("Tienes horas extra en curso. Termínalas antes de marcar tu jornada normal")
                )
            }

            val ahora = System.currentTimeMillis()
            val fecha = fechaHoy()

            var entity = dao.obtenerJornadaDelDia(trabajadorId, fecha)
            if (entity == null) {
                dao.insertarJornada(JornadaEntity(trabajadorId = trabajadorId, fecha = fecha))
                entity = dao.obtenerJornadaDelDia(trabajadorId, fecha)
            }
            if (entity == null) {
                return Result.failure(Exception("No se pudo crear la jornada de hoy"))
            }

            val siguiente = entity.toDomain().siguienteMarcacion()

            if (siguiente == Marcacion.COMPLETA) {
                return Result.failure(Exception("Ya completaste las 4 marcaciones de hoy"))
            }

            if (siguiente != Marcacion.LLEGADA && dao.obtenerPermisoActivo(trabajadorId) != null) {
                return Result.failure(
                    Exception("Tienes un permiso activo. Registra tu regreso antes de marcar")
                )
            }

            when (siguiente) {
                Marcacion.LLEGADA -> dao.actualizarJornada(
                    entity.copy(horaLlegadaMillis = ahora, horaEntrada = horaDelDia(ahora))
                )

                Marcacion.SALIDA_DESAYUNO -> dao.actualizarJornada(
                    entity.copy(salidaDesayunoMillis = ahora)
                )

                Marcacion.REGRESO_DESAYUNO -> dao.actualizarJornada(
                    entity.copy(regresoDesayunoMillis = ahora)
                )

                Marcacion.SALIDA_FINAL -> {
                    val conSalida = entity.copy(
                        horaSalidaMillis = ahora,
                        horaSalida = horaDelDia(ahora)
                    )
                    val efectivos = conSalida.toDomain().calcularMinutosEfectivos()

                    dao.actualizarJornada(
                        conSalida.copy(
                            minutosEfectivos = efectivos,
                            horasTrabajadas = efectivos / 60,
                            diaCompleto = efectivos >= MINUTOS_POR_DIA
                        )
                    )

                    sumarMinutos(trabajadorId, efectivos)
                }

                Marcacion.COMPLETA -> Unit
            }

            Result.success(siguiente)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // ----- Horas extra (después de terminar la jornada) -----
    suspend fun iniciarExtra(trabajadorId: Int): Result<Unit> {
        return try {
            if (dao.obtenerJornadaExtraActiva(trabajadorId) != null) {
                return Result.failure(Exception("Ya tienes horas extra en curso"))
            }

            val hoy = dao.obtenerJornadaDelDia(trabajadorId, fechaHoy())
            val jornadaEnCurso = hoy != null &&
                    hoy.horaLlegadaMillis != null &&
                    hoy.horaSalidaMillis == null
            if (jornadaEnCurso) {
                return Result.failure(Exception("Primero termina tu jornada normal con la salida final"))
            }

            if (dao.obtenerPermisoActivo(trabajadorId) != null) {
                return Result.failure(Exception("Tienes un permiso activo. Registra tu regreso primero"))
            }

            val ahora = System.currentTimeMillis()
            dao.insertarJornada(
                JornadaEntity(
                    trabajadorId = trabajadorId,
                    fecha = fechaHoy(),
                    horaEntrada = horaDelDia(ahora),
                    horaLlegadaMillis = ahora,
                    esExtra = true
                )
            )
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun finalizarExtra(trabajadorId: Int): Result<Int> {
        return try {
            val extra = dao.obtenerJornadaExtraActiva(trabajadorId)
                ?: return Result.failure(Exception("No tienes horas extra en curso"))

            if (dao.obtenerPermisoActivo(trabajadorId) != null) {
                return Result.failure(Exception("Registra tu regreso del permiso antes de terminar"))
            }

            val ahora = System.currentTimeMillis()
            val conSalida = extra.copy(
                horaSalidaMillis = ahora,
                horaSalida = horaDelDia(ahora)
            )
            val efectivos = conSalida.toDomain().calcularMinutosEfectivos()

            dao.actualizarJornada(
                conSalida.copy(
                    minutosEfectivos = efectivos,
                    horasTrabajadas = efectivos / 60
                )
            )
            sumarMinutos(trabajadorId, efectivos)

            Result.success(efectivos)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // ----- Permisos (jornada normal o sesión de horas extra) -----
    suspend fun iniciarPermiso(trabajadorId: Int, motivo: String): Result<Unit> {
        return try {
            if (motivo.isBlank()) {
                return Result.failure(Exception("Escribe el motivo del permiso"))
            }

            val extra = dao.obtenerJornadaExtraActiva(trabajadorId)
            val jornada = dao.obtenerJornadaDelDia(trabajadorId, fechaHoy())
            val enJornada = jornada != null &&
                    jornada.horaLlegadaMillis != null &&
                    jornada.horaSalidaMillis == null

            if (extra == null && !enJornada) {
                return Result.failure(Exception("Solo puedes pedir permiso durante tu jornada"))
            }
            if (dao.obtenerPermisoActivo(trabajadorId) != null) {
                return Result.failure(Exception("Ya tienes un permiso activo"))
            }

            dao.insertarPermiso(
                PermisoEntity(
                    trabajadorId = trabajadorId,
                    fecha = fechaHoy(),
                    motivo = motivo.trim(),
                    horaSalidaMillis = System.currentTimeMillis(),
                    enExtra = extra != null
                )
            )
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun finalizarPermiso(trabajadorId: Int): Result<Int> {
        return try {
            val activo = dao.obtenerPermisoActivo(trabajadorId)
                ?: return Result.failure(Exception("No tienes un permiso activo"))

            val ahora = System.currentTimeMillis()
            val minutos = ((ahora - activo.horaSalidaMillis) / 60_000L).toInt().coerceAtLeast(0)

            dao.actualizarPermiso(activo.copy(horaRegresoMillis = ahora))

            val destino = if (activo.enExtra) {
                dao.obtenerJornadaExtraActiva(trabajadorId)
            } else {
                dao.obtenerJornadaDelDia(trabajadorId, activo.fecha)
            }
            if (destino != null) {
                dao.actualizarJornada(
                    destino.copy(minutosPermiso = destino.minutosPermiso + minutos)
                )
            }
            Result.success(minutos)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // ----- Gastos -----
    suspend fun agregarGasto(concepto: String, monto: Double, fotoReciboPath: String): Result<Unit> {
        return try {
            dao.insertarGasto(
                GastoEntity(
                    concepto = concepto.trim(),
                    monto = monto,
                    fecha = fechaHoy(),
                    fotoReciboPath = fotoReciboPath
                )
            )
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun eliminarGasto(gasto: Gasto) {
        dao.eliminarGasto(gasto.toEntity())
    }

    // ----- Préstamos y deudas -----
    suspend fun agregarPrestamo(
        trabajadorId: Int,
        tipo: TipoPrestamo,
        monto: Double,
        motivo: String
    ): Result<Unit> {
        return try {
            if (monto <= 0) {
                return Result.failure(Exception("Escribe un monto mayor a cero"))
            }
            val trabajador = dao.obtenerTrabajadorPorId(trabajadorId)
                ?: return Result.failure(Exception("Trabajador no encontrado"))

            dao.insertarPrestamo(
                PrestamoEntity(
                    trabajadorId = trabajadorId,
                    trabajadorNombre = trabajador.nombre,
                    tipo = tipo.name,
                    monto = monto,
                    motivo = motivo.trim(),
                    fecha = fechaHoy()
                )
            )
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun alternarPrestamoSaldado(prestamo: Prestamo) {
        dao.actualizarPrestamo(prestamo.copy(saldada = !prestamo.saldada).toEntity())
    }

    suspend fun eliminarPrestamo(prestamo: Prestamo) {
        dao.eliminarPrestamo(prestamo.toEntity())
    }

    // ----- Pedidos persistentes en el celular -----
    suspend fun crearPedido(pedido: Pedido, itemsIds: String = ""): Result<Long> {
        return try {
            val idGenerado = dao.insertarPedido(pedido.copy(id = null).toEntity(itemsIds))
            Result.success(idGenerado)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun actualizarPedido(pedido: Pedido): Result<Unit> {
        return try {
            dao.actualizarPedido(pedido.toEntity())
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun eliminarPedido(pedido: Pedido): Result<Unit> {
        return try {
            dao.eliminarPedido(pedido.toEntity())
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // ----- Pago de nómina (versión anterior por días; se reemplaza en la Fase 5) -----
    suspend fun pagarNomina(trabajadorId: Int, dias: Int, firmaPath: String): Result<ReportePago> {
        return try {
            val trabajador = dao.obtenerTrabajadorPorId(trabajadorId)
                ?: return Result.failure(Exception("Trabajador no encontrado"))

            val disponibles = trabajador.minutosAcumulados / MINUTOS_POR_DIA
            if (dias <= 0) {
                return Result.failure(Exception("Indica cuántos días vas a pagar"))
            }
            if (dias > disponibles) {
                return Result.failure(
                    Exception("Solo hay $disponibles día(s) disponibles para pagar")
                )
            }
            if (firmaPath.isBlank()) {
                return Result.failure(Exception("Falta la firma del trabajador"))
            }

            val monto = dias * trabajador.pagoPorDia
            val reporte = ReportePagoEntity(
                trabajadorId = trabajadorId,
                trabajadorNombre = trabajador.nombre,
                fechaPago = fechaHoy(),
                diasPagados = dias,
                montoPagado = monto,
                firmaPath = firmaPath
            )

            dao.insertarReportePago(reporte)
            dao.actualizarTrabajador(
                trabajador.copy(
                    minutosAcumulados = trabajador.minutosAcumulados - dias * MINUTOS_POR_DIA
                )
            )
            Result.success(reporte.toDomain())
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // ----- Liquidación de nómina: paga días y horas sueltas, y limpia el historial -----
    suspend fun liquidarNomina(
        trabajadorId: Int,
        metodo: MetodoPago,
        firmaPath: String
    ): Result<ReportePago> {
        return try {
            val trabajador = dao.obtenerTrabajadorPorId(trabajadorId)
                ?: return Result.failure(Exception("Trabajador no encontrado"))

            if (trabajador.minutosAcumulados <= 0) {
                return Result.failure(Exception("No hay tiempo acumulado para pagar"))
            }
            if (firmaPath.isBlank()) {
                return Result.failure(Exception("Falta la firma del trabajador"))
            }

            val dias = trabajador.minutosAcumulados / MINUTOS_POR_DIA
            val sueltos = trabajador.minutosAcumulados % MINUTOS_POR_DIA
            val monto = (trabajador.minutosAcumulados * trabajador.pagoPorDia / MINUTOS_POR_DIA)
                .roundToLong()
                .toDouble()

            val reporte = ReportePagoEntity(
                trabajadorId = trabajadorId,
                trabajadorNombre = trabajador.nombre,
                fechaPago = fechaHoy(),
                diasPagados = dias,
                minutosSueltosPagados = sueltos,
                montoPagado = monto,
                metodoPago = metodo.name,
                firmaPath = firmaPath
            )

            dao.insertarReportePago(reporte)
            dao.actualizarTrabajador(trabajador.copy(minutosAcumulados = 0))
            dao.eliminarJornadasDeTrabajador(trabajadorId)

            Result.success(reporte.toDomain())
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}