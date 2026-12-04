package com.example.app_nueva_panchovilla.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.app_nueva_panchovilla.model.Jornada
import com.example.app_nueva_panchovilla.model.MINUTOS_POR_DIA
import com.example.app_nueva_panchovilla.model.Marcacion
import com.example.app_nueva_panchovilla.model.Permiso
import com.example.app_nueva_panchovilla.model.Trabajador
import com.example.app_nueva_panchovilla.model.formatearHoraMillis
import com.example.app_nueva_panchovilla.model.formatearMinutos
import com.example.app_nueva_panchovilla.model.siguienteMarcacion

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TrabajadorHomeScreen(
    trabajador: Trabajador?,
    jornada: Jornada?,
    extraActiva: Jornada?,
    permisoActivo: Permiso?,
    mensaje: String?,
    onMensajeMostrado: () -> Unit,
    onMarcar: () -> Unit,
    onIniciarExtra: () -> Unit,
    onFinalizarExtra: () -> Unit,
    onIniciarPermiso: (String) -> Unit,
    onFinalizarPermiso: () -> Unit,
    onCerrarSesion: () -> Unit,
    modifier: Modifier = Modifier
) {
    val snackbarHostState = remember { SnackbarHostState() }
    var motivo by remember { mutableStateOf("") }

    LaunchedEffect(mensaje) {
        if (mensaje != null) {
            snackbarHostState.showSnackbar(mensaje)
            onMensajeMostrado()
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = { Text("🤠 Mi jornada") },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    titleContentColor = MaterialTheme.colorScheme.onPrimary
                ),
                actions = {
                    TextButton(onClick = onCerrarSesion) {
                        Text("Salir", color = MaterialTheme.colorScheme.onPrimary)
                    }
                }
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { innerPadding ->

        if (trabajador == null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.Center
            ) {
                Text("Cargando perfil...")
            }
            return@Scaffold
        }

        val siguiente = jornada?.siguienteMarcacion() ?: Marcacion.LLEGADA
        val jornadaEnCurso = jornada != null &&
                jornada.horaLlegadaMillis != null &&
                jornada.horaSalidaMillis == null
        val enExtra = extraActiva != null
        val puedePedirPermiso = jornadaEnCurso || enExtra

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {

            // ----- Perfil -----
            Card(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(56.dp)
                            .background(MaterialTheme.colorScheme.primaryContainer, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = trabajador.nombre.take(1).uppercase(),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Column(modifier = Modifier.padding(start = 16.dp)) {
                        Text(
                            text = trabajador.nombre,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(trabajador.cargo, style = MaterialTheme.typography.bodyMedium)
                        Text("C.C. ${trabajador.cedula}", style = MaterialTheme.typography.bodySmall)
                    }
                }
            }

            // ----- Bolsa de horas -----
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "⏱ Mi bolsa de horas",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "${trabajador.diasDisponibles} día(s) completos",
                        style = MaterialTheme.typography.headlineSmall
                    )
                    Text(
                        text = "Horas sueltas: ${formatearMinutos(trabajador.minutosSobrantes)}",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Text(
                        text = "Total acumulado: ${formatearMinutos(trabajador.minutosAcumulados)}",
                        style = MaterialTheme.typography.bodySmall
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    LinearProgressIndicator(
                        progress = trabajador.minutosSobrantes / MINUTOS_POR_DIA.toFloat(),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text(
                        text = "Te faltan ${MINUTOS_POR_DIA - trabajador.minutosSobrantes} min para completar el siguiente día (7.5 h = 1 día)",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }

            // ----- Marcaciones de hoy -----
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "🕒 Marcaciones de hoy",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    FilaMarcacion("Llegada", jornada?.horaLlegadaMillis)
                    FilaMarcacion("Salida a desayuno", jornada?.salidaDesayunoMillis)
                    FilaMarcacion("Regreso de desayuno", jornada?.regresoDesayunoMillis)
                    FilaMarcacion("Salida final", jornada?.horaSalidaMillis)

                    if (jornada != null && jornada.minutosPermiso > 0) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Permisos de hoy: ${jornada.minutosPermiso} min",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                    if (jornada != null && jornada.horaSalidaMillis != null) {
                        Text(
                            text = "Tiempo efectivo de hoy: ${formatearMinutos(jornada.minutosEfectivos)}",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                    Button(
                        onClick = onMarcar,
                        enabled = siguiente != Marcacion.COMPLETA && permisoActivo == null && !enExtra,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(siguiente.texto)
                    }
                    if (permisoActivo != null) {
                        Text(
                            text = "Registra tu regreso del permiso para seguir marcando.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                    if (enExtra) {
                        Text(
                            text = "Termina tus horas extra para marcar tu jornada normal.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }

            // ----- Horas extra -----
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "🌙 Horas extra",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(8.dp))

                    if (extraActiva != null) {
                        Text(
                            text = "Horas extra en curso desde las ${formatearHoraMillis(extraActiva.horaLlegadaMillis)}",
                            style = MaterialTheme.typography.bodyMedium
                        )
                        if (extraActiva.minutosPermiso > 0) {
                            Text(
                                text = "Permisos en estas horas extra: ${extraActiva.minutosPermiso} min",
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Button(
                            onClick = onFinalizarExtra,
                            enabled = permisoActivo == null,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("⏹ Terminar horas extra")
                        }
                        if (permisoActivo != null) {
                            Text(
                                text = "Registra tu regreso del permiso para poder terminar.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                    } else {
                        Text(
                            text = if (jornadaEnCurso) {
                                "Termina primero tu jornada normal con la salida final para poder hacer horas extra."
                            } else {
                                "¿Vas a trabajar más horas? Inícialas aquí: se cuentan desde que empiezas hasta que terminas, descontando tus permisos."
                            },
                            style = MaterialTheme.typography.bodySmall
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedButton(
                            onClick = onIniciarExtra,
                            enabled = !jornadaEnCurso && permisoActivo == null,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("▶ Hacer horas extra")
                        }
                    }
                }
            }

            // ----- Permisos -----
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "🚪 Permisos",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(8.dp))

                    if (permisoActivo != null) {
                        Text("Permiso activo: ${permisoActivo.motivo}")
                        Text(
                            text = "Salida: ${formatearHoraMillis(permisoActivo.horaSalidaMillis)} (tu tiempo está en pausa)",
                            style = MaterialTheme.typography.bodySmall
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Button(
                            onClick = onFinalizarPermiso,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Registrar mi regreso")
                        }
                    } else if (puedePedirPermiso) {
                        OutlinedTextField(
                            value = motivo,
                            onValueChange = { motivo = it },
                            label = { Text("Motivo del permiso") },
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedButton(
                            onClick = {
                                onIniciarPermiso(motivo)
                                motivo = ""
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Pedir permiso (pausa mi tiempo)")
                        }
                    } else {
                        Text(
                            text = "Puedes pedir permiso durante tu jornada o durante tus horas extra.",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun FilaMarcacion(etiqueta: String, millis: Long?) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(etiqueta, style = MaterialTheme.typography.bodyMedium)
        Text(
            text = formatearHoraMillis(millis),
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Bold
        )
    }
}