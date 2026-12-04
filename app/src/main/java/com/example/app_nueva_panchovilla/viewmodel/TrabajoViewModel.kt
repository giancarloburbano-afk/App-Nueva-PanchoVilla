package com.example.app_nueva_panchovilla.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.app_nueva_panchovilla.data.repository.TrabajoRepository
import com.example.app_nueva_panchovilla.data.repository.fechaHoy
import com.example.app_nueva_panchovilla.model.FiltroJornada
import com.example.app_nueva_panchovilla.model.Gasto
import com.example.app_nueva_panchovilla.model.Jornada
import com.example.app_nueva_panchovilla.model.MetodoPago
import com.example.app_nueva_panchovilla.model.Pedido
import com.example.app_nueva_panchovilla.model.Permiso
import com.example.app_nueva_panchovilla.model.Prestamo
import com.example.app_nueva_panchovilla.model.ReportePago
import com.example.app_nueva_panchovilla.model.Rol
import com.example.app_nueva_panchovilla.model.Sesion
import com.example.app_nueva_panchovilla.model.TipoPrestamo
import com.example.app_nueva_panchovilla.model.Trabajador
import com.example.app_nueva_panchovilla.model.formatearMinutos
import com.example.app_nueva_panchovilla.model.formatoPrecio
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

typealias MapaSaldos = Map<Int, Double>

class TrabajoViewModel(private val repository: TrabajoRepository) : ViewModel() {

    private fun <T> flujo(origen: Flow<T>, inicial: T): StateFlow<T> =
        origen.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), inicial)

    // ----- Datos -----
    val trabajadores: StateFlow<List<Trabajador>> =
        flujo(repository.trabajadores, emptyList())

    val todasLasJornadas: StateFlow<List<Jornada>> =
        flujo(repository.jornadas, emptyList())

    val permisos: StateFlow<List<Permiso>> =
        flujo(repository.permisos, emptyList())

    val gastos: StateFlow<List<Gasto>> =
        flujo(repository.gastos, emptyList())

    val reportesPago: StateFlow<List<ReportePago>> =
        flujo(repository.reportesPago, emptyList())

    val prestamos: StateFlow<List<Prestamo>> =
        flujo(repository.prestamos, emptyList())

    val pedidos: StateFlow<List<Pedido>> =
        flujo(repository.pedidos, emptyList())

    /**
     * Saldo de préstamos y deudas por trabajador (solo las no saldadas).
     * Positivo = el trabajador nos debe. Negativo = le debemos al trabajador.
     */
    val saldosPrestamos: StateFlow<MapaSaldos> =
        flujo(
            repository.prestamos.map { lista ->
                lista
                    .filter { !it.saldada }
                    .groupBy { it.trabajadorId }
                    .mapValues { (_, items) ->
                        items.sumOf { p ->
                            if (p.tipo == TipoPrestamo.PRESTAMO) p.monto else -p.monto
                        }
                    }
            },
            emptyMap()
        )

    /** Egresos = gastos + nóminas pagadas. Los ingresos salen de los pedidos ENVIADOS. */
    val totalEgresos: StateFlow<Double> =
        flujo(
            combine(repository.gastos, repository.reportesPago) { g, r ->
                g.sumOf { it.monto } + r.sumOf { it.montoPagado }
            },
            0.0
        )

    // ----- Filtros de jornadas -----
    private val _filtroActual = MutableStateFlow(FiltroJornada.TODAS)
    val filtroActual: StateFlow<FiltroJornada> = _filtroActual.asStateFlow()

    private val _trabajadorFiltroId = MutableStateFlow<Int?>(null)
    val trabajadorFiltroId: StateFlow<Int?> = _trabajadorFiltroId.asStateFlow()

    val jornadasFiltradas: StateFlow<List<Jornada>> =
        flujo(
            combine(todasLasJornadas, _filtroActual, _trabajadorFiltroId) { jornadas, filtro, trabajadorId ->
                jornadas
                    .filter { trabajadorId == null || it.trabajadorId == trabajadorId }
                    .filter {
                        when (filtro) {
                            FiltroJornada.TODAS -> true
                            FiltroJornada.HORAS_EXTRA -> it.esExtra
                            FiltroJornada.PENDIENTES -> !it.pagada
                        }
                    }
            },
            emptyList()
        )

    fun cambiarFiltro(filtro: FiltroJornada) {
        _filtroActual.value = filtro
    }

    fun filtrarPorTrabajador(trabajadorId: Int?) {
        _trabajadorFiltroId.value = trabajadorId
    }

    // ----- Sesión y roles -----
    private val _sesion = MutableStateFlow<Sesion?>(null)
    val sesion: StateFlow<Sesion?> = _sesion.asStateFlow()

    private val _mensaje = MutableStateFlow<String?>(null)
    val mensaje: StateFlow<String?> = _mensaje.asStateFlow()

    fun limpiarMensaje() {
        _mensaje.value = null
    }

    /** Trabajador que inició sesión (null si es el jefe o no hay sesión). */
    val trabajadorActual: StateFlow<Trabajador?> =
        flujo(
            combine(trabajadores, _sesion) { lista, sesion ->
                val id = sesion?.trabajadorId
                if (id == null) null else lista.firstOrNull { it.id == id }
            },
            null
        )

    /** Jornada normal de hoy del trabajador que inició sesión (sin horas extra). */
    val jornadaHoy: StateFlow<Jornada?> =
        flujo(
            combine(todasLasJornadas, _sesion) { jornadas, sesion ->
                val id = sesion?.trabajadorId
                if (id == null) null
                else jornadas.firstOrNull {
                    it.trabajadorId == id && it.fecha == fechaHoy() && !it.esExtra
                }
            },
            null
        )

    /** Sesión de horas extra en curso del trabajador que inició sesión. */
    val extraActiva: StateFlow<Jornada?> =
        flujo(
            combine(todasLasJornadas, _sesion) { jornadas, sesion ->
                val id = sesion?.trabajadorId
                if (id == null) null
                else jornadas.firstOrNull {
                    it.trabajadorId == id && it.esExtra && it.horaSalidaMillis == null
                }
            },
            null
        )

    /** Permiso activo (sin regreso) del trabajador que inició sesión. */
    val permisoActivo: StateFlow<Permiso?> =
        flujo(
            combine(permisos, _sesion) { lista, sesion ->
                val id = sesion?.trabajadorId
                if (id == null) null
                else lista.firstOrNull { it.trabajadorId == id && it.activo }
            },
            null
        )

    fun loginJefe(clave: String): Boolean {
        return if (repository.esClaveJefe(clave)) {
            _sesion.value = Sesion(rol = Rol.JEFE)
            true
        } else {
            _mensaje.value = "Clave incorrecta"
            false
        }
    }

    fun loginTrabajador(cedula: String, onExito: () -> Unit = {}) {
        viewModelScope.launch {
            if (cedula.isBlank()) {
                _mensaje.value = "Escribe tu número de cédula"
                return@launch
            }
            val trabajador = repository.buscarTrabajadorPorCedula(cedula)
            if (trabajador == null) {
                _mensaje.value = "No existe un trabajador con esa cédula"
            } else {
                _sesion.value = Sesion(rol = Rol.TRABAJADOR, trabajadorId = trabajador.id)
                onExito()
            }
        }
    }

    fun cerrarSesion() {
        _sesion.value = null
    }

    // ----- Trabajadores -----
    fun agregarTrabajador(trabajador: Trabajador) {
        viewModelScope.launch {
            if (trabajador.nombre.isBlank() || trabajador.cargo.isBlank() || trabajador.pagoPorDia <= 0) {
                _mensaje.value = "Completa nombre, cargo y pago por día"
                return@launch
            }
            repository.agregarTrabajador(trabajador)
                .onSuccess { _mensaje.value = "Trabajador registrado" }
                .onFailure { _mensaje.value = it.message ?: "Error al registrar trabajador" }
        }
    }

    fun actualizarTrabajador(trabajador: Trabajador) {
        viewModelScope.launch {
            if (trabajador.nombre.isBlank() || trabajador.cargo.isBlank() || trabajador.pagoPorDia <= 0) return@launch
            repository.actualizarTrabajador(trabajador)
            _mensaje.value = "Trabajador actualizado"
        }
    }

    fun eliminarTrabajador(trabajador: Trabajador) {
        viewModelScope.launch {
            repository.eliminarTrabajador(trabajador)
            if (_trabajadorFiltroId.value == trabajador.id) {
                _trabajadorFiltroId.value = null
            }
            _mensaje.value = "Trabajador eliminado"
        }
    }

    // Botón de prueba: se elimina en la Fase 5
    fun sumarDiaPrueba(trabajadorId: Int) {
        viewModelScope.launch {
            repository.sumarMinutosPrueba(trabajadorId)
            _mensaje.value = "Se sumó 1 día (450 min) de prueba"
        }
    }

    // ----- Jornadas manuales -----
    fun registrarJornada(jornada: Jornada) {
        viewModelScope.launch {
            repository.registrarJornada(jornada)
            _mensaje.value = "Jornada registrada"
        }
    }

    fun actualizarJornada(jornada: Jornada) {
        viewModelScope.launch {
            repository.actualizarJornada(jornada)
            _mensaje.value = "Jornada actualizada"
        }
    }

    fun cambiarEstadoPago(jornada: Jornada) {
        viewModelScope.launch {
            repository.cambiarEstadoPago(jornada)
        }
    }

    fun eliminarJornada(jornada: Jornada) {
        viewModelScope.launch {
            repository.eliminarJornada(jornada)
            _mensaje.value = "Jornada eliminada"
        }
    }

    // ----- Las 4 marcaciones diarias -----
    fun marcarSiguiente(trabajadorId: Int) {
        viewModelScope.launch {
            repository.marcarSiguiente(trabajadorId)
                .onSuccess { marcacion -> _mensaje.value = "Registrado: ${marcacion.texto}" }
                .onFailure { _mensaje.value = it.message ?: "Error al marcar" }
        }
    }

    // ----- Horas extra -----
    fun iniciarExtra(trabajadorId: Int) {
        viewModelScope.launch {
            repository.iniciarExtra(trabajadorId)
                .onSuccess { _mensaje.value = "Horas extra iniciadas" }
                .onFailure { _mensaje.value = it.message ?: "No se pudieron iniciar las horas extra" }
        }
    }

    fun finalizarExtra(trabajadorId: Int) {
        viewModelScope.launch {
            repository.finalizarExtra(trabajadorId)
                .onSuccess { mins -> _mensaje.value = "Horas extra registradas: ${formatearMinutos(mins)}" }
                .onFailure { _mensaje.value = it.message ?: "No se pudieron terminar las horas extra" }
        }
    }

    // ----- Permisos -----
    fun iniciarPermiso(trabajadorId: Int, motivo: String) {
        viewModelScope.launch {
            repository.iniciarPermiso(trabajadorId, motivo)
                .onSuccess { _mensaje.value = "Permiso iniciado (tiempo en pausa)" }
                .onFailure { _mensaje.value = it.message ?: "No se pudo iniciar permiso" }
        }
    }

    fun finalizarPermiso(trabajadorId: Int) {
        viewModelScope.launch {
            repository.finalizarPermiso(trabajadorId)
                .onSuccess { mins -> _mensaje.value = "Regreso registrado ($mins min descontados)" }
                .onFailure { _mensaje.value = it.message ?: "No se pudo finalizar permiso" }
        }
    }

    // ----- Gastos -----
    fun agregarGasto(concepto: String, monto: Double, fotoReciboPath: String = "") {
        viewModelScope.launch {
            if (concepto.isBlank() || monto <= 0) {
                _mensaje.value = "Ingresa concepto y monto válido"
                return@launch
            }
            repository.agregarGasto(concepto, monto, fotoReciboPath)
                .onSuccess { _mensaje.value = "Gasto guardado" }
                .onFailure { _mensaje.value = it.message ?: "Error al guardar gasto" }
        }
    }

    fun eliminarGasto(gasto: Gasto) {
        viewModelScope.launch {
            repository.eliminarGasto(gasto)
            _mensaje.value = "Gasto eliminado"
        }
    }

    // ----- Préstamos y deudas -----
    fun agregarPrestamo(trabajadorId: Int, tipo: TipoPrestamo, monto: Double, motivo: String) {
        viewModelScope.launch {
            repository.agregarPrestamo(trabajadorId, tipo, monto, motivo)
                .onSuccess { _mensaje.value = "${tipo.texto} registrado" }
                .onFailure { _mensaje.value = it.message ?: "No se pudo registrar" }
        }
    }

    fun alternarPrestamoSaldado(prestamo: Prestamo) {
        viewModelScope.launch { repository.alternarPrestamoSaldado(prestamo) }
    }

    fun eliminarPrestamo(prestamo: Prestamo) {
        viewModelScope.launch {
            repository.eliminarPrestamo(prestamo)
            _mensaje.value = "Registro eliminado"
        }
    }

    // ----- Pedidos guardados en el celular -----
    fun crearPedido(pedido: Pedido, itemsIds: String = "", onGuardado: (Long) -> Unit = {}) {
        viewModelScope.launch {
            repository.crearPedido(pedido, itemsIds)
                .onSuccess { id ->
                    _mensaje.value = "Pedido #$id guardado"
                    onGuardado(id)
                }
                .onFailure { _mensaje.value = it.message ?: "Error al guardar pedido" }
        }
    }

    fun actualizarPedido(pedido: Pedido) {
        viewModelScope.launch {
            repository.actualizarPedido(pedido)
                .onSuccess { _mensaje.value = "Pedido actualizado" }
                .onFailure { _mensaje.value = it.message ?: "Error al actualizar pedido" }
        }
    }

    fun marcarPedidoEnviado(pedido: Pedido, fotoEvidenciaPath: String) {
        viewModelScope.launch {
            repository.actualizarPedido(
                pedido.copy(
                    estado = "ENVIADO",
                    fotoEvidenciaPath = fotoEvidenciaPath
                )
            )
                .onSuccess { _mensaje.value = "Pedido marcado como ENVIADO" }
                .onFailure { _mensaje.value = it.message ?: "Error al marcar como enviado" }
        }
    }

    fun eliminarPedido(pedido: Pedido) {
        viewModelScope.launch {
            repository.eliminarPedido(pedido)
                .onSuccess { _mensaje.value = "Pedido eliminado" }
                .onFailure { _mensaje.value = it.message ?: "Error al eliminar pedido" }
        }
    }

    // ----- Pago de nómina -----
    fun pagarNomina(trabajadorId: Int, dias: Int, firmaPath: String, onExito: () -> Unit = {}) {
        viewModelScope.launch {
            repository.pagarNomina(trabajadorId, dias, firmaPath)
                .onSuccess { reporte ->
                    _mensaje.value = "Pago de ${formatoPrecio(reporte.montoPagado)} registrado"
                    onExito()
                }
                .onFailure { _mensaje.value = it.message ?: "No se pudo procesar el pago" }
        }
    }

    fun liquidarNomina(
        trabajadorId: Int,
        metodo: MetodoPago,
        firmaPath: String,
        onExito: () -> Unit = {}
    ) {
        viewModelScope.launch {
            repository.liquidarNomina(trabajadorId, metodo, firmaPath)
                .onSuccess { reporte ->
                    _mensaje.value = "Pago de ${formatoPrecio(reporte.montoPagado)} registrado (${metodo.texto})"
                    onExito()
                }
                .onFailure { _mensaje.value = it.message ?: "No se pudo procesar el pago" }
        }
    }
}