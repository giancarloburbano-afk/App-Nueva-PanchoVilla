package com.example.app_nueva_panchovilla.model

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

// ---------------------------------------------------------------
// Constantes de negocio
// ---------------------------------------------------------------
const val CLAVE_JEFE = "1234"
const val MINUTOS_POR_DIA = 450 // 7:30 a. m. a 3:30 p. m. (8 h) - 30 min descanso = 7.5 h (450 min)
const val DESCANSO_MINUTOS = 30 // 30 minutos de descanso para desayunar

// ---------------------------------------------------------------
// Roles y sesión
// ---------------------------------------------------------------
enum class Rol { JEFE, TRABAJADOR }

data class Sesion(
    val rol: Rol,
    val trabajadorId: Int? = null
)

// ---------------------------------------------------------------
// Modelos de dominio
// ---------------------------------------------------------------
data class Trabajador(
    val id: Int = 0,
    val nombre: String,
    val cargo: String,
    val pagoPorDia: Double,
    val pagoPorHora: Double = 0.0,
    val cedula: String = "",
    val celular: String = "",
    val fotoPath: String = "",
    val minutosAcumulados: Int = 0
) {
    val diasDisponibles: Int
        get() = minutosAcumulados / MINUTOS_POR_DIA

    val minutosSobrantes: Int
        get() = minutosAcumulados % MINUTOS_POR_DIA

    /** Valor por hora suelta configurable (si no se indicó, calcula pagoPorDia / 7.5). */
    val valorHora: Double
        get() = if (pagoPorHora > 0.0) pagoPorHora else pagoPorDia / 7.5

    /** Total acumulado = (días completos * pagoPorDia) + (horas sueltas * valorHora). */
    val totalAcumulado: Double
        get() {
            val pagoDias = diasDisponibles * pagoPorDia
            val pagoSueltos = (minutosSobrantes / 60.0) * valorHora
            return pagoDias + pagoSueltos
        }
}

data class Jornada(
    val id: Int = 0,
    val trabajadorId: Int,
    val nombreTrabajador: String = "",
    val fecha: String,
    val horaEntrada: Int = 450,  // Minutos desde 00:00 (450 = 7:30 a. m.)
    val horaSalida: Int = 930,   // Minutos desde 00:00 (930 = 3:30 p. m.)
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

fun Jornada.siguienteMarcacion(): Marcacion = when {
    horaLlegadaMillis == null -> Marcacion.LLEGADA
    salidaDesayunoMillis == null -> Marcacion.SALIDA_DESAYUNO
    regresoDesayunoMillis == null -> Marcacion.REGRESO_DESAYUNO
    horaSalidaMillis == null -> Marcacion.SALIDA_FINAL
    else -> Marcacion.COMPLETA
}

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

fun Permiso.calcularMinutos(): Int {
    val regreso = horaRegresoMillis ?: return 0
    return ((regreso - horaSalidaMillis) / 60_000L).toInt().coerceAtLeast(0)
}

// ---------------------------------------------------------------
// Cálculo de turno manual (7:30 a. m. a 3:30 p. m. - 30 min descanso = 450 min / 7.5 h)
// Soporta valores en minutos desde medianoche (ej: 450 = 7:30 a. m., 930 = 3:30 p. m.)
// y mantiene compatibilidad si hay registros antiguos en horas (0..24).
// ---------------------------------------------------------------
data class CalculoTurno(
    val minutosEfectivos: Int,
    val horasTrabajadas: Int,
    val diaCompleto: Boolean,
    val minutosExtra: Int,
    val minutosDebidos: Int
)

fun normalizarAMinutosDelDia(valor: Int): Int =
    if (valor <= 24) valor * 60 else valor

fun calcularTurno(horaEntrada: Int, horaSalida: Int): CalculoTurno {
    val entradaMin = normalizarAMinutosDelDia(horaEntrada)
    val salidaMin = normalizarAMinutosDelDia(horaSalida)
    val brutos = (salidaMin - entradaMin).coerceAtLeast(0)
    val efectivos = (brutos - DESCANSO_MINUTOS).coerceAtLeast(0)
    val esDiaCompleto = efectivos >= MINUTOS_POR_DIA
    val extra = if (efectivos > MINUTOS_POR_DIA) efectivos - MINUTOS_POR_DIA else 0
    val debidos = if (efectivos < MINUTOS_POR_DIA) MINUTOS_POR_DIA - efectivos else 0
    return CalculoTurno(
        minutosEfectivos = efectivos,
        horasTrabajadas = efectivos / 60,
        diaCompleto = esDiaCompleto,
        minutosExtra = extra,
        minutosDebidos = debidos
    )
}

// ---------------------------------------------------------------
// Formateo
// ---------------------------------------------------------------
fun formatearHora(valor: Int): String {
    val totalMin = normalizarAMinutosDelDia(valor)
    val h24 = (totalMin / 60) % 24
    val min = totalMin % 60
    val minStr = min.toString().padStart(2, '0')
    return when {
        totalMin == 1440 || h24 == 0 -> "12:$minStr a. m."
        h24 < 12 -> "$h24:$minStr a. m."
        h24 == 12 -> "12:$minStr p. m."
        else -> "${h24 - 12}:$minStr p. m."
    }
}

fun formatearHoraMillis(millis: Long?): String {
    if (millis == null) return "--:--"
    return SimpleDateFormat("hh:mm a", Locale.getDefault()).format(Date(millis))
}

fun formatearMinutos(minutos: Int): String {
    val h = minutos / 60
    val m = minutos % 60
    return if (m == 0) "$h h" else "$h h $m min"
}