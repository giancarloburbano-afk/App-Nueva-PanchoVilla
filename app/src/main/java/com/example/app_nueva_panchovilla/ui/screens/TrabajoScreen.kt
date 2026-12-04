package com.example.app_nueva_panchovilla.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.app_nueva_panchovilla.model.FiltroJornada
import com.example.app_nueva_panchovilla.model.Jornada
import com.example.app_nueva_panchovilla.model.Trabajador
import com.example.app_nueva_panchovilla.model.calcularTurno
import com.example.app_nueva_panchovilla.model.formatearHora
import com.example.app_nueva_panchovilla.model.formatearHoraMillis
import com.example.app_nueva_panchovilla.model.formatearMinutos
import com.example.app_nueva_panchovilla.model.formatoPrecio
import com.example.app_nueva_panchovilla.ui.components.JornadaDialog
import com.example.app_nueva_panchovilla.ui.components.TrabajadorDialog
import com.example.app_nueva_panchovilla.viewmodel.TrabajoViewModel

@Composable
fun TrabajoScreen(
    modifier: Modifier,
    viewModel: TrabajoViewModel
) {
    val trabajadores by viewModel.trabajadores.collectAsState()
    val todasLasJornadas by viewModel.todasLasJornadas.collectAsState()
    val jornadasFiltradas by viewModel.jornadasFiltradas.collectAsState()
    val filtroActual by viewModel.filtroActual.collectAsState()
    val trabajadorFiltroId by viewModel.trabajadorFiltroId.collectAsState()

    var busqueda by remember { mutableStateOf("") }

    var mostrarDialogoTrabajador by remember { mutableStateOf(false) }
    var trabajadorAEditar by remember { mutableStateOf<Trabajador?>(null) }
    var trabajadorAEliminar by remember { mutableStateOf<Trabajador?>(null) }

    var mostrarDialogoJornada by remember { mutableStateOf(false) }
    var jornadaAEditar by remember { mutableStateOf<Jornada?>(null) }

    val diasAcumuladosTotales = trabajadores.sumOf { it.diasDisponibles }
    val turnosExtraCount = todasLasJornadas.count { it.esExtra }

    val trabajadoresVisibles = trabajadores.filter {
        it.nombre.contains(busqueda, ignoreCase = true)
    }

    LazyColumn(
        modifier = modifier,
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Resumen general
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer
                )
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceAround
                ) {
                    DatoResumen("Trabajadores", "${trabajadores.size}")
                    DatoResumen("Días acumulados", "$diasAcumuladosTotales")
                    DatoResumen("Turnos extra", "$turnosExtraCount")
                }
            }
        }

        // Botones principales de registro
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        trabajadorAEditar = null
                        mostrarDialogoTrabajador = true
                    },
                    modifier = Modifier.weight(1f)
                ) {
                    Text("+ Trabajador")
                }

                Button(
                    onClick = {
                        jornadaAEditar = null
                        mostrarDialogoJornada = true
                    },
                    enabled = trabajadores.isNotEmpty(),
                    modifier = Modifier.weight(1f)
                ) {
                    Text("+ Registrar turno")
                }
            }
        }

        // Sección de Trabajadores con días, horas sueltas y tarifa día/hora
        item {
            Column {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Trabajadores (${trabajadoresVisibles.size})",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    if (trabajadorFiltroId != null) {
                        TextButton(onClick = { viewModel.filtrarPorTrabajador(null) }) {
                            Text("Ver todos")
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                OutlinedTextField(
                    value = busqueda,
                    onValueChange = { busqueda = it },
                    label = { Text("🔍 Buscar trabajador por nombre") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(8.dp))

                if (trabajadores.isEmpty()) {
                    Text(
                        text = "Agrega tu primer trabajador para empezar. Con su cédula podrá iniciar sesión y marcar su asistencia.",
                        style = MaterialTheme.typography.bodyMedium
                    )
                } else if (trabajadoresVisibles.isEmpty()) {
                    Text(
                        text = "Ningún trabajador coincide con la búsqueda.",
                        style = MaterialTheme.typography.bodyMedium
                    )
                } else {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        items(trabajadoresVisibles, key = { it.id }) { trabajador ->
                            val estaSeleccionado = trabajador.id == trabajadorFiltroId
                            TarjetaTrabajadorDetallada(
                                trabajador = trabajador,
                                seleccionado = estaSeleccionado,
                                onSeleccionar = {
                                    viewModel.filtrarPorTrabajador(
                                        if (estaSeleccionado) null else trabajador.id
                                    )
                                },
                                onEditar = {
                                    trabajadorAEditar = trabajador
                                    mostrarDialogoTrabajador = true
                                },
                                onEliminar = {
                                    trabajadorAEliminar = trabajador
                                }
                            )
                        }
                    }
                }
            }
        }

        // Filtros de Jornadas (Todas, Con horas extra, Sin pagar)
        item {
            Column {
                Text(
                    text = "Historial de turnos (${jornadasFiltradas.size})",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(8.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(FiltroJornada.entries) { filtro ->
                        FilterChip(
                            selected = filtro == filtroActual,
                            onClick = { viewModel.cambiarFiltro(filtro) },
                            label = { Text(filtro.texto) }
                        )
                    }
                }
            }
        }

        if (jornadasFiltradas.isEmpty()) {
            item {
                Text(
                    text = "No hay turnos registrados para este filtro.",
                    style = MaterialTheme.typography.bodyMedium
                )
            }
        } else {
            items(jornadasFiltradas, key = { it.id }) { jornada ->
                TarjetaJornadaDetallada(
                    jornada = jornada,
                    onEditar = {
                        jornadaAEditar = jornada
                        mostrarDialogoJornada = true
                    },
                    onEliminar = { viewModel.eliminarJornada(jornada) }
                )
            }
        }
    }

    // Confirmación antes de eliminar un trabajador
    val porEliminar = trabajadorAEliminar
    if (porEliminar != null) {
        AlertDialog(
            onDismissRequest = { trabajadorAEliminar = null },
            title = { Text("Eliminar trabajador") },
            text = {
                Text("¿Estás seguro de que deseas eliminar a ${porEliminar.nombre}? Esta acción no se puede deshacer.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.eliminarTrabajador(porEliminar)
                        trabajadorAEliminar = null
                    }
                ) {
                    Text("Sí, eliminar")
                }
            },
            dismissButton = {
                TextButton(onClick = { trabajadorAEliminar = null }) {
                    Text("Cancelar")
                }
            }
        )
    }

    if (mostrarDialogoTrabajador) {
        TrabajadorDialog(
            trabajadorInicial = trabajadorAEditar,
            onDismiss = { mostrarDialogoTrabajador = false },
            onGuardar = { nombre, cargo, pagoPorDia, pagoPorHora, cedula, celular, fotoPath ->
                val actual = trabajadorAEditar
                if (actual == null) {
                    viewModel.agregarTrabajador(
                        Trabajador(
                            nombre = nombre,
                            cargo = cargo,
                            pagoPorDia = pagoPorDia,
                            pagoPorHora = pagoPorHora,
                            cedula = cedula,
                            celular = celular,
                            fotoPath = fotoPath
                        )
                    )
                } else {
                    viewModel.actualizarTrabajador(
                        actual.copy(
                            nombre = nombre,
                            cargo = cargo,
                            pagoPorDia = pagoPorDia,
                            pagoPorHora = pagoPorHora,
                            cedula = cedula,
                            celular = celular,
                            fotoPath = fotoPath
                        )
                    )
                }
                mostrarDialogoTrabajador = false
            }
        )
    }

    if (mostrarDialogoJornada && trabajadores.isNotEmpty()) {
        JornadaDialog(
            trabajadores = trabajadores,
            jornadaInicial = jornadaAEditar,
            onDismiss = { mostrarDialogoJornada = false },
            onGuardar = { trabajadorId, fecha, horaEntrada, horaSalida ->
                val calculo = calcularTurno(horaEntrada, horaSalida)
                val actual = jornadaAEditar
                if (actual == null) {
                    viewModel.registrarJornada(
                        Jornada(
                            trabajadorId = trabajadorId,
                            fecha = fecha,
                            horaEntrada = horaEntrada,
                            horaSalida = horaSalida,
                            horasTrabajadas = calculo.horasTrabajadas,
                            diaCompleto = calculo.diaCompleto,
                            horasExtra = calculo.minutosExtra / 60,
                            horasDebidas = calculo.minutosDebidos / 60
                        )
                    )
                } else {
                    viewModel.actualizarJornada(
                        actual.copy(
                            trabajadorId = trabajadorId,
                            fecha = fecha,
                            horaEntrada = horaEntrada,
                            horaSalida = horaSalida,
                            horasTrabajadas = calculo.horasTrabajadas,
                            diaCompleto = calculo.diaCompleto,
                            horasExtra = calculo.minutosExtra / 60,
                            horasDebidas = calculo.minutosDebidos / 60
                        )
                    )
                }
                mostrarDialogoJornada = false
            }
        )
    }
}

@Composable
private fun DatoResumen(etiqueta: String, valor: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = valor,
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = etiqueta,
            style = MaterialTheme.typography.bodySmall
        )
    }
}

@Composable
private fun TarjetaTrabajadorDetallada(
    trabajador: Trabajador,
    seleccionado: Boolean,
    onSeleccionar: () -> Unit,
    onEditar: () -> Unit,
    onEliminar: () -> Unit
) {
    Card(
        modifier = Modifier
            .width(270.dp)
            .clickable { onSeleccionar() },
        border = if (seleccionado) {
            BorderStroke(2.dp, MaterialTheme.colorScheme.primary)
        } else {
            null
        },
        colors = CardDefaults.cardColors(
            containerColor = if (seleccionado) {
                MaterialTheme.colorScheme.secondaryContainer
            } else {
                MaterialTheme.colorScheme.surfaceContainerLow
            }
        )
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(
                text = trabajador.nombre,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "${trabajador.cargo} · C.C. ${trabajador.cedula.ifBlank { "Sin cédula" }}",
                style = MaterialTheme.typography.bodySmall
            )

            HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))

            Text(
                text = "⏱ Días: ${trabajador.diasDisponibles} · Horas sueltas: ${formatearMinutos(trabajador.minutosSobrantes)}",
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = "💵 Día: ${formatoPrecio(trabajador.pagoPorDia)} · Hora: ${formatoPrecio(trabajador.valorHora)}",
                style = MaterialTheme.typography.bodySmall
            )
            Text(
                text = "💰 Ganado: ${formatoPrecio(trabajador.totalAcumulado)}",
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )

            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                TextButton(onClick = onEditar) { Text("✏️ Editar") }
                TextButton(onClick = onEliminar) {
                    Text("🗑️", color = MaterialTheme.colorScheme.error)
                }
            }
        }
    }
}

@Composable
private fun TarjetaJornadaDetallada(
    jornada: Jornada,
    onEditar: () -> Unit,
    onEliminar: () -> Unit
) {
    val esMarcacionReal = jornada.horaLlegadaMillis != null

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
        )
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = jornada.nombreTrabajador.ifBlank { "Trabajador #${jornada.trabajadorId}" },
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "📅 ${jornada.fecha}",
                        style = MaterialTheme.typography.bodySmall
                    )
                }

                Surface(
                    shape = MaterialTheme.shapes.small,
                    color = if (jornada.esExtra) {
                        MaterialTheme.colorScheme.tertiaryContainer
                    } else {
                        MaterialTheme.colorScheme.secondaryContainer
                    }
                ) {
                    Text(
                        text = if (jornada.esExtra) "🌙 Horas extra" else "☀️ Jornada normal",
                        style = MaterialTheme.typography.labelMedium,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            if (esMarcacionReal) {
                val salidaTexto = if (jornada.horaSalidaMillis != null) {
                    formatearHoraMillis(jornada.horaSalidaMillis)
                } else {
                    "En curso"
                }
                Text(
                    text = "🕒 ${formatearHoraMillis(jornada.horaLlegadaMillis)} → $salidaTexto",
                    style = MaterialTheme.typography.bodyMedium
                )
            } else {
                Text(
                    text = "🕒 ${formatearHora(jornada.horaEntrada)} → ${formatearHora(jornada.horaSalida)} (descuento 30 min descanso)",
                    style = MaterialTheme.typography.bodyMedium
                )
            }

            if (jornada.minutosPermiso > 0) {
                Text(
                    text = "🚪 Permisos descontados: ${jornada.minutosPermiso} min",
                    style = MaterialTheme.typography.bodySmall
                )
            }

            Text(
                text = "⏱ Tiempo efectivo: ${formatearMinutos(jornada.minutosEfectivos)}",
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Bold
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                if (!esMarcacionReal) {
                    TextButton(onClick = onEditar) { Text("✏️ Editar") }
                }
                TextButton(onClick = onEliminar) {
                    Text("🗑️ Eliminar", color = MaterialTheme.colorScheme.error)
                }
            }
        }
    }
}