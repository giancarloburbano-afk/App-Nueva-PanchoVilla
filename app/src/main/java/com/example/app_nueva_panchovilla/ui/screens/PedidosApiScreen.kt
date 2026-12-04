package com.example.app_nueva_panchovilla.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import coil.compose.AsyncImage
import com.example.app_nueva_panchovilla.model.Pedido
import com.example.app_nueva_panchovilla.model.formatoPrecio
import com.example.app_nueva_panchovilla.util.FotoHelper
import java.io.File

private const val FILTRO_TODOS = "TODOS"
private const val FILTRO_PENDIENTE = "PENDIENTE"
private const val FILTRO_ENVIADO = "ENVIADO"

@Composable
fun PedidosApiScreen(
    modifier: Modifier = Modifier,
    pedidos: List<Pedido>,
    cargando: Boolean,
    operando: Boolean,
    error: String?,
    onRecargar: () -> Unit,
    onIrAElegirSombreros: (nombre: String, cedula: String, celular: String, direccion: String, ciudad: String) -> Unit,
    onActualizarPedido: (Pedido) -> Unit,
    onEliminarPedido: (Pedido) -> Unit,
    onMarcarEnviado: (Pedido, String) -> Unit
) {
    val context = LocalContext.current

    var mostrarNuevoClienteDialog by remember { mutableStateOf(false) }
    var pedidoAEditar by remember { mutableStateOf<Pedido?>(null) }
    var pedidoAEliminar by remember { mutableStateOf<Pedido?>(null) }
    var filtro by remember { mutableStateOf(FILTRO_TODOS) }

    // ----- Cámara para la foto de evidencia -----
    var pedidoEnvio by remember { mutableStateOf<Pedido?>(null) }
    var rutaPendiente by remember { mutableStateOf("") }

    val camaraLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.TakePicture()
    ) { tomada ->
        val pedido = pedidoEnvio
        if (tomada && pedido != null) {
            onMarcarEnviado(pedido, rutaPendiente)
        }
        pedidoEnvio = null
    }

    fun lanzarCamara() {
        try {
            val (ruta, uri) = FotoHelper.crearArchivoFoto(context, "ENVIO")
            rutaPendiente = ruta
            camaraLauncher.launch(uri)
        } catch (e: Exception) {
            val pedido = pedidoEnvio
            pedidoEnvio = null
            if (pedido != null) {
                onMarcarEnviado(pedido, "")
            }
            Toast.makeText(
                context,
                "No se pudo abrir la cámara (${e.localizedMessage ?: "error"}). Pedido marcado como ENVIADO.",
                Toast.LENGTH_LONG
            ).show()
        }
    }

    val permisoLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { concedido ->
        if (concedido) {
            lanzarCamara()
        } else {
            pedidoEnvio = null
            Toast.makeText(context, "Se requiere permiso de cámara para tomar la evidencia", Toast.LENGTH_SHORT).show()
        }
    }

    fun pedirFotoEvidencia(pedido: Pedido) {
        pedidoEnvio = pedido
        val tienePermiso = ContextCompat.checkSelfPermission(
            context, Manifest.permission.CAMERA
        ) == PackageManager.PERMISSION_GRANTED
        if (tienePermiso) lanzarCamara() else permisoLauncher.launch(Manifest.permission.CAMERA)
    }

    val pedidosVisibles = pedidos.filter { filtro == FILTRO_TODOS || it.estado == filtro }
    val totalEnviado = pedidos.filter { it.estado == FILTRO_ENVIADO }.sumOf { it.total }

    Box(modifier = modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Pedidos (${pedidosVisibles.size})",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        TextButton(
                            onClick = onRecargar,
                            enabled = !cargando && !operando
                        ) {
                            Text("🔄")
                        }
                        Button(
                            onClick = { mostrarNuevoClienteDialog = true },
                            enabled = !operando
                        ) {
                            Text("+ Nuevo pedido")
                        }
                    }
                }
            }

            if (operando || cargando) {
                item {
                    LinearProgressIndicator(
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            if (error != null) {
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.errorContainer
                        )
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = error,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                style = MaterialTheme.typography.bodyMedium
                            )
                            Button(onClick = onRecargar, enabled = !cargando) {
                                Text("Reintentar")
                            }
                        }
                    }
                }
            }

            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer
                    )
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(
                            text = "Ventas despachadas (ENVIADO)",
                            style = MaterialTheme.typography.labelLarge
                        )
                        Text(
                            text = formatoPrecio(totalEnviado),
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(
                        listOf(
                            FILTRO_TODOS to "Todos (${pedidos.size})",
                            FILTRO_PENDIENTE to "Pendientes (${pedidos.count { it.estado == FILTRO_PENDIENTE }})",
                            FILTRO_ENVIADO to "Enviados (${pedidos.count { it.estado == FILTRO_ENVIADO }})"
                        )
                    ) { (valor, texto) ->
                        FilterChip(
                            selected = filtro == valor,
                            onClick = { filtro = valor },
                            label = { Text(texto) }
                        )
                    }
                }
            }

            if (!cargando && pedidosVisibles.isEmpty()) {
                item {
                    Text(
                        text = "No hay pedidos en esta sección. Toca \"+ Nuevo pedido\" para ingresar los datos del cliente y elegir sus sombreros.",
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }

            items(pedidosVisibles, key = { it.id ?: it.hashCode() }) { pedido ->
                PedidoCard(
                    pedido = pedido,
                    onEditar = { pedidoAEditar = pedido },
                    onEliminar = { pedidoAEliminar = pedido },
                    onMarcarEnviado = { pedirFotoEvidencia(pedido) }
                )
            }
        }
    }

    if (mostrarNuevoClienteDialog) {
        DatosClientePedidoDialog(
            onDismiss = { mostrarNuevoClienteDialog = false },
            onContinuar = { nombre, cedula, celular, direccion, ciudad ->
                mostrarNuevoClienteDialog = false
                onIrAElegirSombreros(nombre, cedula, celular, direccion, ciudad)
            }
        )
    }

    val editando = pedidoAEditar
    if (editando != null) {
        EditarPedidoDialog(
            pedidoInicial = editando,
            onDismiss = { pedidoAEditar = null },
            onGuardar = { actualizado ->
                onActualizarPedido(actualizado)
                pedidoAEditar = null
            }
        )
    }

    val porEliminar = pedidoAEliminar
    if (porEliminar != null) {
        AlertDialog(
            onDismissRequest = { pedidoAEliminar = null },
            title = { Text("Eliminar pedido") },
            text = { Text("¿Seguro que quieres eliminar el pedido de ${porEliminar.clienteNombre}?") },
            confirmButton = {
                Button(onClick = {
                    onEliminarPedido(porEliminar)
                    pedidoAEliminar = null
                }) {
                    Text("Eliminar")
                }
            },
            dismissButton = {
                TextButton(onClick = { pedidoAEliminar = null }) {
                    Text("Cancelar")
                }
            }
        )
    }
}

@Composable
private fun PedidoCard(
    pedido: Pedido,
    onEditar: () -> Unit,
    onEliminar: () -> Unit,
    onMarcarEnviado: () -> Unit
) {
    val enviado = pedido.estado == FILTRO_ENVIADO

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
                        text = "Pedido #${pedido.id ?: ""} · ${pedido.clienteNombre}",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "📅 ${pedido.fecha}",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
                Surface(
                    shape = MaterialTheme.shapes.small,
                    color = if (enviado) {
                        MaterialTheme.colorScheme.secondaryContainer
                    } else {
                        MaterialTheme.colorScheme.tertiaryContainer
                    }
                ) {
                    Text(
                        text = if (enviado) "✅ ENVIADO" else "⏳ PENDIENTE",
                        style = MaterialTheme.typography.labelMedium,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Text("🎩 ${pedido.cantidad} × ${pedido.detalleSombreros}", style = MaterialTheme.typography.bodyMedium)
            Text(
                text = "📍 ${pedido.clienteDireccion}, ${pedido.clienteCiudad}",
                style = MaterialTheme.typography.bodySmall
            )
            Text(
                text = "🪪 C.C. ${pedido.clienteCedula} · 📱 ${pedido.clienteCelular}",
                style = MaterialTheme.typography.bodySmall
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = formatoPrecio(pedido.total),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )

            if (enviado && pedido.fotoEvidenciaPath.isNotBlank() && File(pedido.fotoEvidenciaPath).exists()) {
                Spacer(modifier = Modifier.height(8.dp))
                Text("📸 Evidencia de envío", style = MaterialTheme.typography.labelMedium)
                AsyncImage(
                    model = File(pedido.fotoEvidenciaPath),
                    contentDescription = "Evidencia del pedido de ${pedido.clienteNombre}",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(160.dp)
                        .clip(MaterialTheme.shapes.medium)
                )
            }

            HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (!enviado) {
                    Button(onClick = onMarcarEnviado) {
                        Text("📷 Marcar ENVIADO")
                    }
                } else {
                    Spacer(modifier = Modifier.height(1.dp))
                }
                Row {
                    TextButton(onClick = onEditar) { Text("✏️ Editar") }
                    TextButton(onClick = onEliminar) {
                        Text("🗑️", color = MaterialTheme.colorScheme.tertiary)
                    }
                }
            }
        }
    }
}

@Composable
private fun DatosClientePedidoDialog(
    onDismiss: () -> Unit,
    onContinuar: (nombre: String, cedula: String, celular: String, direccion: String, ciudad: String) -> Unit
) {
    var nombre by remember { mutableStateOf("") }
    var cedula by remember { mutableStateOf("") }
    var celular by remember { mutableStateOf("") }
    var direccion by remember { mutableStateOf("") }
    var ciudad by remember { mutableStateOf("") }

    val esValido = nombre.isNotBlank() &&
            cedula.isNotBlank() &&
            celular.length == 10 &&
            direccion.isNotBlank() &&
            ciudad.isNotBlank()

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Datos del cliente") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = nombre,
                    onValueChange = { nombre = it },
                    label = { Text("Nombre del cliente") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = cedula,
                    onValueChange = { cedula = it.filter { c -> c.isDigit() } },
                    label = { Text("Cédula") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = celular,
                    onValueChange = { celular = it.filter { c -> c.isDigit() }.take(10) },
                    label = { Text("Celular") },
                    supportingText = { Text("10 dígitos (${celular.length}/10)") },
                    isError = celular.isNotEmpty() && celular.length != 10,
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = direccion,
                    onValueChange = { direccion = it },
                    label = { Text("Dirección") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = ciudad,
                    onValueChange = { ciudad = it },
                    label = { Text("Ciudad") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                enabled = esValido,
                onClick = {
                    onContinuar(
                        nombre.trim(),
                        cedula.trim(),
                        celular.trim(),
                        direccion.trim(),
                        ciudad.trim()
                    )
                }
            ) {
                Text("Ir a elegir sombreros")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancelar") }
        }
    )
}

@Composable
private fun EditarPedidoDialog(
    pedidoInicial: Pedido,
    onDismiss: () -> Unit,
    onGuardar: (Pedido) -> Unit
) {
    var nombre by remember { mutableStateOf(pedidoInicial.clienteNombre) }
    var cedula by remember { mutableStateOf(pedidoInicial.clienteCedula) }
    var celular by remember { mutableStateOf(pedidoInicial.clienteCelular) }
    var direccion by remember { mutableStateOf(pedidoInicial.clienteDireccion) }
    var ciudad by remember { mutableStateOf(pedidoInicial.clienteCiudad) }
    var detalle by remember { mutableStateOf(pedidoInicial.detalleSombreros) }
    var cantidadTexto by remember { mutableStateOf(pedidoInicial.cantidad.toString()) }
    var totalTexto by remember { mutableStateOf(pedidoInicial.total.toLong().toString()) }

    val cantidad = cantidadTexto.toIntOrNull() ?: 0
    val total = totalTexto.toDoubleOrNull() ?: 0.0
    val esValido = nombre.isNotBlank() && cedula.isNotBlank() && celular.length == 10 &&
            direccion.isNotBlank() && ciudad.isNotBlank() && detalle.isNotBlank() &&
            cantidad > 0 && total > 0

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Editar pedido") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = nombre,
                    onValueChange = { nombre = it },
                    label = { Text("Nombre del cliente") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = cedula,
                    onValueChange = { cedula = it.filter { c -> c.isDigit() } },
                    label = { Text("Cédula") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = celular,
                    onValueChange = { celular = it.filter { c -> c.isDigit() }.take(10) },
                    label = { Text("Celular") },
                    supportingText = { Text("10 dígitos (${celular.length}/10)") },
                    isError = celular.isNotEmpty() && celular.length != 10,
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = direccion,
                    onValueChange = { direccion = it },
                    label = { Text("Dirección") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = ciudad,
                    onValueChange = { ciudad = it },
                    label = { Text("Ciudad") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = detalle,
                    onValueChange = { detalle = it },
                    label = { Text("Sombreros") },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = cantidadTexto,
                    onValueChange = { cantidadTexto = it.filter { c -> c.isDigit() } },
                    label = { Text("Cantidad") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = totalTexto,
                    onValueChange = { totalTexto = it.filter { c -> c.isDigit() } },
                    label = { Text("Total (COP)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                enabled = esValido,
                onClick = {
                    onGuardar(
                        pedidoInicial.copy(
                            clienteNombre = nombre.trim(),
                            clienteCedula = cedula.trim(),
                            clienteCelular = celular.trim(),
                            clienteDireccion = direccion.trim(),
                            clienteCiudad = ciudad.trim(),
                            detalleSombreros = detalle.trim(),
                            cantidad = cantidad,
                            total = total
                        )
                    )
                }
            ) {
                Text("Guardar")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancelar") }
        }
    )
}