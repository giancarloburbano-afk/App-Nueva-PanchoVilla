package com.example.app_nueva_panchovilla.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.app_nueva_panchovilla.data.repository.PedidoRepository
import com.example.app_nueva_panchovilla.model.Pedido
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class PedidoViewModel(
    private val repository: PedidoRepository = PedidoRepository()
) : ViewModel() {

    private val _pedidos = MutableStateFlow<List<Pedido>>(emptyList())
    val pedidos: StateFlow<List<Pedido>> = _pedidos.asStateFlow()

    /** true mientras se descarga la lista de pedidos. */
    private val _cargando = MutableStateFlow(false)
    val cargando: StateFlow<Boolean> = _cargando.asStateFlow()

    /** true mientras se crea, edita o elimina un pedido. */
    private val _operando = MutableStateFlow(false)
    val operando: StateFlow<Boolean> = _operando.asStateFlow()

    /** Error al cargar la lista; la pantalla lo muestra y permite reintentar. */
    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error.asStateFlow()

    /** Mensaje corto para el Snackbar (pedido guardado, eliminado, error al guardar...). */
    private val _mensaje = MutableStateFlow<String?>(null)
    val mensaje: StateFlow<String?> = _mensaje.asStateFlow()

    init {
        cargarPedidos()
    }

    /** Recarga la lista sin borrar el mensaje que haya en pantalla. */
    private suspend fun refrescarLista() {
        repository.obtenerPedidos()
            .onSuccess { lista ->
                _pedidos.value = lista.reversed()
                _error.value = null
            }
            .onFailure { e ->
                _error.value = e.message ?: "Error al cargar pedidos"
            }
    }

    fun cargarPedidos() {
        viewModelScope.launch {
            _cargando.value = true
            _error.value = null
            refrescarLista()
            _cargando.value = false
        }
    }

    fun crearPedido(pedido: Pedido, onExito: () -> Unit = {}) {
        viewModelScope.launch {
            _operando.value = true
            repository.crearPedido(pedido)
                .onSuccess {
                    _mensaje.value = "Pedido guardado correctamente"
                    refrescarLista()
                    onExito()
                }
                .onFailure { e ->
                    _mensaje.value = e.message ?: "No se pudo crear el pedido"
                }
            _operando.value = false
        }
    }

    fun actualizarPedido(pedido: Pedido, onExito: () -> Unit = {}) {
        val id = pedido.id
        if (id.isNullOrBlank()) {
            _mensaje.value = "El pedido no tiene ID válido"
            return
        }
        viewModelScope.launch {
            _operando.value = true
            repository.actualizarPedido(id, pedido)
                .onSuccess {
                    _mensaje.value = "Pedido actualizado"
                    refrescarLista()
                    onExito()
                }
                .onFailure { e ->
                    _mensaje.value = e.message ?: "No se pudo actualizar el pedido"
                }
            _operando.value = false
        }
    }

    fun marcarEnviado(pedido: Pedido, fotoEvidenciaPath: String) {
        val actualizado = pedido.copy(
            estado = "ENVIADO",
            fotoEvidenciaPath = fotoEvidenciaPath.ifBlank { pedido.fotoEvidenciaPath }
        )
        actualizarPedido(actualizado)
    }

    fun eliminarPedido(pedido: Pedido) {
        val id = pedido.id
        if (id.isNullOrBlank()) {
            _mensaje.value = "No se puede eliminar un pedido sin ID"
            return
        }
        viewModelScope.launch {
            _operando.value = true
            repository.eliminarPedido(id)
                .onSuccess {
                    _mensaje.value = "Pedido eliminado"
                    refrescarLista()
                }
                .onFailure { e ->
                    _mensaje.value = e.message ?: "No se pudo eliminar el pedido"
                }
            _operando.value = false
        }
    }

    fun limpiarMensaje() {
        _mensaje.value = null
    }
}