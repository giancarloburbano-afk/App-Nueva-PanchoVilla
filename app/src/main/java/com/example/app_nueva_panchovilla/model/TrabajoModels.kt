package com.example.app_nueva_panchovilla.model

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

// ---------------------------------------------------------------
// Constantes de negocio
// ---------------------------------------------------------------
const val CLAVE_JEFE = "1234"
const val MINUTOS_POR_DIA = 450 // 7.5 horas efectivas = 1 día completo pagable
const val DESCANSO_MINUTOS = 30 // descanso que se descuenta en los turnos manuales

// ---------------------------------------------------------------
// Roles y sesión
// ---------------------------------------------------------------
enum class Rol { JEFE, TRABAJADOR }

data class Sesion(
    val rol: Rol,
    val trabajadorId: Int? = null // solo se llena cuando el rol es TRABAJADOR
)

// ---------------------------------------------------------------
// Modelos de dominio
// ---------------------------------------------------------------
data class Trabajador(
    val id: Int = 0,
    val nombre: String,
    val cargo: String,
    val pagoPorDia: Double,
    val cedula: String = "",
    val celular: String = "",
    val fotoPath: String = "",
    val minutosAcumulados: Int = 0
) {
    val diasDisponibles: Int
        get() = minutosAcumulados / MINUTOS_POR_DIA

    val minutosSobrantes: Int
        get() = minutosAcumulados % MINUTOS_POR_DIA

    /** Pago por hora: el día tiene 7.5 horas efectivas. */
    val valorHora: Double
        get() = pagoPorDia / 7.5

    /** Lo que ha ganado hasta el momento (días completos + horas sueltas). */
    val totalAcumulado: Double
        get() = minutosAcumulados * pagoPorDia / MINUTOS_POR_DIA
}

data class Jornada(
    val id: Int = 0,
    val trabajadorId: Int,
    val nombreTrabajador: String = "",
    val fecha: String,
    val horaEntrada: Int = 0, // Ej: 7 (7:00 a. m.)
    val horaSalida: Int = 0,  // Ej: 15 (3:00 p. m.)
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
    val esExtra: Boolean = false
)

data class Permiso(
    val id: Int = 0,
    val trabajadorId: Int,
    val fecha: String,
    val motivo: String,
    val horaSalidaMillis: Long,
    val horaRegresoMillis: Long? = null,
    val enExtra: Boolean = false
) {
    val activo: Boolean
        get() = horaRegresoMillis == null
}

data class Gasto(
    val id: Int = 0,
    val concepto: String,
    val monto: Double,
    val fecha: String,
    val fotoReciboPath: String = ""
)

data class ReportePago(
    val id: Int = 0,
    val trabajadorId: Int,
    val trabajadorNombre: String,
    val fechaPago: String,
    val diasPagados: Int,
    val minutosSueltosPagados: Int = 0,
    val montoPagado: Double,
    val metodoPago: MetodoPago = MetodoPago.EFECTIVO,
    val firmaPath: String = ""
)

// ---------------------------------------------------------------
// Pagos, préstamos y deudas
// ---------------------------------------------------------------
enum class MetodoPago(val texto: String) {
    EFECTIVO("Efectivo"),
    TRANSFERENCIA("Transferencia")
}

enum class TipoPrestamo(val texto: String) {
    PRESTAMO("Préstamo al trabajador"),
    DEUDA("Deuda con el trabajador")
}

data class Prestamo(
    val id: Int = 0,
    val trabajadorId: Int,
    val trabajadorNombre: String,
    val tipo: TipoPrestamo,
    val monto: Double,
    val motivo: String,
    val fecha: String,
    val saldada: Boolean = false
)

// ---------------------------------------------------------------
// Filtros del historial de turnos
// ---------------------------------------------------------------
enum class FiltroJornada(val texto: String) {
    TODAS("Todas"),
    HORAS_EXTRA("Con horas extra"),
    PENDIENTES("Sin pagar")
}

// ---------------------------------------------------------------
// Marcaciones diarias
// ---------------------------------------------------------------
enum class Marcacion(val texto: String) {
    LLEGADA("Marcar llegada"),
    SALIDA_DESAYUNO("Salir a desayuno"),
    REGRESO_DESAYUNO("Regresar de desayuno"),
    SALIDA_FINAL("Marcar salida final"),
    COMPLETA("Jornada completa")
}

/** Indica cuál es la siguiente marcación que le toca al trabajador. */
fun Jornada.siguienteMarcacion(): Marcacion = when {
    horaLlegadaMillis == null -> Marcacion.LLEGADA
    salidaDesayunoMillis == null -> Marcacion.SALIDA_DESAYUNO
    regresoDesayunoMillis == null -> Marcacion.REGRESO_DESAYUNO
    horaSalidaMillis == null -> Marcacion.SALIDA_FINAL
    else -> Marcacion.COMPLETA
}

/**
 * Minutos efectivos de trabajo:
 * (salida final - llegada) - (tiempo de desayuno) - (minutos de permiso).
 * Devuelve 0 mientras la jornada no tenga llegada y salida final.
 * Sirve también para las sesiones de horas extra (no tienen desayuno).
 */
fun Jornada.calcularMinutosEfectivos(): Int {
    val llegada = horaLlegadaMillis ?: return 0
    val salida = horaSalidaMillis ?: return 0

    val totalMinutos = (salida - llegada) / 60_000L

    val desayunoMinutos = if (salidaDesayunoMillis != null && regresoDesayunoMillis != null) {
        (regresoDesayunoMillis - salidaDesayunoMillis) / 60_000L
    } else {
        0L
    }

    return (totalMinutos - desayunoMinutos - minutosPermiso).toInt().coerceAtLeast(0)
}

/** Minutos de un permiso ya cerrado (con regreso). Si sigue activo devuelve 0. */
fun Permiso.calcularMinutos(): Int {
    val regreso = horaRegresoMillis ?: return 0
    return ((regreso - horaSalidaMillis) / 60_000L).toInt().coerceAtLeast(0)
}

// ---------------------------------------------------------------
// Cálculo antiguo por horas enteras (se conserva por compatibilidad)
// ---------------------------------------------------------------
data class CalculoTurno(
    val horasTrabajadas: Int,
    val diaCompleto: Boolean,
    val horasExtra: Int,
    val horasDebidas: Int
)

// Jornada base de 7:00 a. m. (7) a 3:00 p. m. (15) = 8 horas
fun calcularTurno(horaEntrada: Int, horaSalida: Int): CalculoTurno {
    val trabajadas = (horaSalida - horaEntrada).coerceAtLeast(0)
    val esDiaCompleto = trabajadas >= 8
    val extra = if (trabajadas > 8) trabajadas - 8 else 0
    val debidas = if (trabajadas < 8) 8 - trabajadas else 0
    return CalculoTurno(
        horasTrabajadas = trabajadas,
        diaCompleto = esDiaCompleto,
        horasExtra = extra,
        horasDebidas = debidas
    )
}

// ---------------------------------------------------------------
// Formateo
// ---------------------------------------------------------------
fun formatearHora(hora24: Int): String {
    return when {
        hora24 == 0 || hora24 == 24 -> "12:00 a. m."
        hora24 < 12 -> "$hora24:00 a. m."
        hora24 == 12 -> "12:00 p. m."
        else -> "${hora24 - 12}:00 p. m."
    }
}

/** Convierte millis a hora legible, por ejemplo "07:05 a. m.". */
fun formatearHoraMillis(millis: Long?): String {
    if (millis == null) return "--:--"
    return SimpleDateFormat("hh:mm a", Locale.getDefault()).format(Date(millis))
}

/** Convierte minutos a texto, por ejemplo 450 -> "7 h 30 min". */
fun formatearMinutos(minutos: Int): String {
    val h = minutos / 60
    val m = minutos % 60
    return "$h h $m min"
}