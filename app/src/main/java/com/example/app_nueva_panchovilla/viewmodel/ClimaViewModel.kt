package com.example.app_nueva_panchovilla.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.app_nueva_panchovilla.data.remote.RetrofitClient
import com.example.app_nueva_panchovilla.data.repository.ClimaRepository
import com.example.app_nueva_panchovilla.model.ClimaActual
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class ClimaViewModel(
    private val repository: ClimaRepository = ClimaRepository(RetrofitClient.climaApi)
) : ViewModel() {

    private val _climaActual = MutableStateFlow<ClimaActual?>(null)
    val climaActual: StateFlow<ClimaActual?> = _climaActual.asStateFlow()

    private val _cargando = MutableStateFlow(false)
    val cargando: StateFlow<Boolean> = _cargando.asStateFlow()

    private val _errorClima = MutableStateFlow<String?>(null)
    val errorClima: StateFlow<String?> = _errorClima.asStateFlow()

    init {
        cargarClima()
    }

    fun cargarClima() {
        viewModelScope.launch {
            _cargando.value = true
            _errorClima.value = null
            repository.obtenerClimaActual()
                .onSuccess { clima ->
                    _climaActual.value = clima
                }
                .onFailure { error ->
                    _errorClima.value = error.message ?: "Error al consultar el clima"
                }
            _cargando.value = false
        }
    }
}