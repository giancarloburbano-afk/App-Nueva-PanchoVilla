package com.example.app_nueva_panchovilla.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import coil.compose.AsyncImage
import com.example.app_nueva_panchovilla.model.Gasto
import com.example.app_nueva_panchovilla.model.MetodoPago
import com.example.app_nueva_panchovilla.model.Prestamo
import com.example.app_nueva_panchovilla.model.ReportePago
import com.example.app_nueva_panchovilla.model.TipoPrestamo
import com.example.app_nueva_panchovilla.model.Trabajador
import com.example.app_nueva_panchovilla.model.formatearMinutos
import com.example.app_nueva_panchovilla.model.formatoPrecio
import com.example.app_nueva_panchovilla.ui.components.FirmaCanvas
import com.example.app_nueva_panchovilla.ui.components.crearBitmapFirma
import com.example.app_nueva_panchovilla.util.FotoHelper
import com.example.app_nueva_panchovilla.util.SensorProximidadListener
import java.io.File
import java.io.FileOutputStream
import kotlin.math.abs

private fun textoMonto(valor: Double, oculto: Boolean): String =
    if (oculto) "\$ •••••" else formatoPrecio(valor)

@Composable
fun FinanzasScreen(
    modifier: Modifier = Modifier,
    ingresos: Double,
    gastos: List<Gasto>,
    reportes: List<ReportePago>,
    trabajadores: List<Trabajador>,
    prestamos: List<Prestamo>,
    saldosPrestamos: Map<Int, Double>,
    onAgregarGasto: (concepto: String, monto: Double, fotoPath: String) -> Unit,
    onEliminarGasto: (Gasto) -> Unit,
    onLiquidarNomina: (trabajadorId: Int, metodo: MetodoPago, firmaPath: String) -> Unit,
    onAgregarPrestamo: (trabajadorId: Int, tipo: TipoPrestamo, monto: Double, motivo: String) -> Unit,
    onAlternarPrestamoSaldado: (Prestamo) -> Unit,
    onEliminarPrestamo: (Prestamo) -> Unit
) {
    // Control manual fijo (no se devuelve solo)
    var ocultoManual by remember { mutableStateOf(false) }
    var modoManualActivo by remember { mutableStateOf(false) }

    // Control del sensor físico
    var ocultoPorSensor by remember { mutableStateOf(false) }

    // Si el usuario usó el botón manual, manda el botón; si no, manda el sensor
    val oculto = if (modoManualActivo) ocultoManual else ocultoPorSensor

    var mostrarDialogoGasto by remember { mutableStateOf(false) }
    var mostrarDialogoPrestamo by remember { mutableStateOf(false) }
    var trabajadorAPagar by remember { mutableStateOf<Trabajador?>(null) }

    // Sensor de proximidad: solo actúa si no se ha fijado manualmente con el botón
    SensorProximidadListener(
        activo = true,
        onCambioProximidad = { estaCerca ->
            ocultoPorSensor = estaCerca
            // Si el usuario acerca y aleja la mano expresamente, reactiva el modo automático
            if (estaCerca) {
                modoManualActivo = false
            }
        }
    )

    val totalGastos = gastos.sumOf { it.monto }
    val totalNominas = reportes.sumOf { it.montoPagado }
    val egresos = totalGastos + totalNominas
    val balance = ingresos - egresos

    LazyColumn(
        modifier = modifier,
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // ----- Encabezado y modo privacidad -----
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "💰 Finanzas y nómina",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                OutlinedButton(
                    onClick = {
                        val nuevoEstado = !oculto
                        ocultoManual = nuevoEstado
                        modoManualActivo = true
                    }
                ) {
                    Text(if (oculto) "👁 Mostrar" else "🙈 Ocultar")
                }
            }
            Text(
                text = "Modo Privacidad: toca el botón para fijar visible/oculto, o tapa el sensor superior para ocultar automáticamente.",
                style = MaterialTheme.typography.bodySmall
            )
        }

        // ----- Resumen -----
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer
                )
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "📊 Resumen financiero",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    FilaMonto("Ingresos (pedidos ENVIADOS)", textoMonto(ingresos, oculto))
                    FilaMonto("Egresos totales", textoMonto(egresos, oculto))
                    Text(
                        text = "   Gastos: ${textoMonto(totalGastos, oculto)} · Nóminas: ${textoMonto(totalNominas, oculto)}",
                        style = MaterialTheme.typography.bodySmall
                    )
                    HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Balance",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = textoMonto(balance, oculto),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = when {
                                oculto -> MaterialTheme.colorScheme.onPrimaryContainer
                                balance >= 0 -> MaterialTheme.colorScheme.primary
                                else -> MaterialTheme.colorScheme.error
                            }
                        )
                    }
                }
            }
        }

        // ----- Gastos -----
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Gastos (${gastos.size})",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                Button(onClick = { mostrarDialogoGasto = true }) {
                    Text("+ Gasto")
                }
            }
        }

        if (gastos.isEmpty()) {
            item {
                Text(
                    text = "Aún no hay gastos registrados.",
                    style = MaterialTheme.typography.bodyMedium
                )
            }
        }

        items(gastos, key = { "gasto_${it.id}" }) { gasto ->
            GastoCard(
                gasto = gasto,
                oculto = oculto,
                onEliminar = { onEliminarGasto(gasto) }
            )
        }

        // ----- Nómina -----
        item {
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Nómina",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "Paga días completos (7.5 h) y horas sueltas según la tarifa de cada trabajador.",
                style = MaterialTheme.typography.bodySmall
            )
        }

        if (trabajadores.isEmpty()) {
            item {
                Text(
                    text = "Agrega trabajadores en la pestaña 💻 Trabajo para poder pagarles.",
                    style = MaterialTheme.typography.bodyMedium
                )
            }
        }

        items(trabajadores, key = { "trab_${it.id}" }) { trabajador ->
            NominaCard(
                trabajador = trabajador,
                saldoPrestamo = saldosPrestamos[trabajador.id] ?: 0.0,
                oculto = oculto,
                onPagar = { trabajadorAPagar = trabajador }
            )
        }

        // ----- Préstamos y deudas con trabajadores -----
        item {
            Spacer(modifier = Modifier.height(4.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Préstamos y deudas (${prestamos.size})",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Button(
                    onClick = { mostrarDialogoPrestamo = true },
                    enabled = trabajadores.isNotEmpty(),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                    modifier = Modifier.defaultMinSize(minWidth = 1.dp, minHeight = 32.dp)
                ) {
                    Text(
                        text = "+ Registrar",
                        style = MaterialTheme.typography.labelMedium
                    )
                }
            }
            Text(
                text = "Control de plata prestada a trabajadores o deudas pendientes con ellos.",
                style = MaterialTheme.typography.bodySmall
            )
        }

        if (saldosPrestamos.isNotEmpty()) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.secondaryContainer
                    )
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "📋 Resumen de saldos activos",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        trabajadores.forEach { t ->
                            val saldo = saldosPrestamos[t.id] ?: 0.0
                            if (saldo != 0.0) {
                                val etiqueta = if (saldo > 0) {
                                    "${t.nombre} te debe: ${textoMonto(saldo, oculto)}"
                                } else {
                                    "Le debes a ${t.nombre}: ${textoMonto(abs(saldo), oculto)}"
                                }
                                Text(text = "• $etiqueta", style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }
            }
        }

        if (prestamos.isEmpty()) {
            item {
                Text(
                    text = "No hay préstamos ni deudas registradas.",
                    style = MaterialTheme.typography.bodyMedium
                )
            }
        }

        items(prestamos, key = { "prest_${it.id}" }) { prestamo ->
            PrestamoCard(
                prestamo = prestamo,
                oculto = oculto,
                onAlternarSaldado = { onAlternarPrestamoSaldado(prestamo) },
                onEliminar = { onEliminarPrestamo(prestamo) }
            )
        }

        // ----- Historial de pagos -----
        item {
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Historial de pagos (${reportes.size})",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
        }

        if (reportes.isEmpty()) {
            item {
                Text(
                    text = "Aún no se han registrado pagos de nómina.",
                    style = MaterialTheme.typography.bodyMedium
                )
            }
        }

        items(reportes, key = { "rep_${it.id}" }) { reporte ->
            ReportePagoCard(reporte = reporte, oculto = oculto)
        }
    }

    if (mostrarDialogoGasto) {
        NuevoGastoDialog(
            onCerrar = { mostrarDialogoGasto = false },
            onGuardar = { concepto, monto, fotoPath ->
                onAgregarGasto(concepto, monto, fotoPath)
                mostrarDialogoGasto = false
            }
        )
    }

    if (mostrarDialogoPrestamo && trabajadores.isNotEmpty()) {
        NuevoPrestamoDialog(
            trabajadores = trabajadores,
            onCerrar = { mostrarDialogoPrestamo = false },
            onGuardar = { trabajadorId, tipo, monto, motivo ->
                onAgregarPrestamo(trabajadorId, tipo, monto, motivo)
                mostrarDialogoPrestamo = false
            }
        )
    }

    trabajadorAPagar?.let { trabajador ->
        LiquidarNominaDialog(
            trabajador = trabajador,
            saldoPrestamo = saldosPrestamos[trabajador.id] ?: 0.0,
            onCerrar = { trabajadorAPagar = null },
            onConfirmar = { metodo, firmaPath ->
                onLiquidarNomina(trabajador.id, metodo, firmaPath)
                trabajadorAPagar = null
            }
        )
    }
}

@Composable
private fun FilaMonto(etiqueta: String, monto: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(text = etiqueta, style = MaterialTheme.typography.bodyMedium)
        Text(text = monto, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun GastoCard(
    gasto: Gasto,
    oculto: Boolean,
    onEliminar: () -> Unit
) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (gasto.fotoReciboPath.isNotBlank() && File(gasto.fotoReciboPath).exists()) {
                AsyncImage(
                    model = File(gasto.fotoReciboPath),
                    contentDescription = "Recibo ${gasto.concepto}",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(56.dp)
                        .clip(MaterialTheme.shapes.small)
                )
                Spacer(modifier = Modifier.width(12.dp))
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = gasto.concepto,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = gasto.fecha,
                    style = MaterialTheme.typography.bodySmall
                )
                Text(
                    text = textoMonto(gasto.monto, oculto),
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.error
                )
            }

            TextButton(onClick = onEliminar) {
                Text("🗑️")
            }
        }
    }
}

@Composable
private fun NominaCard(
    trabajador: Trabajador,
    saldoPrestamo: Double,
    oculto: Boolean,
    onPagar: () -> Unit
) {
    val dias = trabajador.diasDisponibles
    val sobrantes = trabajador.minutosSobrantes
    val tieneTiempo = trabajador.minutosAcumulados > 0

    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = trabajador.nombre,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "${trabajador.cargo} · Día: ${textoMonto(trabajador.pagoPorDia, oculto)} · Hora: ${textoMonto(trabajador.valorHora, oculto)}",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Acumulado: $dias día(s) y ${formatearMinutos(sobrantes)}",
                style = MaterialTheme.typography.bodyMedium
            )
            Text(
                text = "Total a pagar: ${textoMonto(trabajador.totalAcumulado, oculto)}",
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )

            if (saldoPrestamo != 0.0) {
                Spacer(modifier = Modifier.height(4.dp))
                val aviso = if (saldoPrestamo > 0) {
                    "⚠️ Préstamo pendiente: te debe ${textoMonto(saldoPrestamo, oculto)}"
                } else {
                    "ℹ️ Deuda pendiente: le debes ${textoMonto(abs(saldoPrestamo), oculto)}"
                }
                Text(
                    text = aviso,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (saldoPrestamo > 0) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.tertiary
                )
            }

            Spacer(modifier = Modifier.height(8.dp))
            Button(
                onClick = onPagar,
                enabled = tieneTiempo,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(if (tieneTiempo) "✍️ Pagar nómina con firma" else "Sin tiempo acumulado por pagar")
            }
        }
    }
}

@Composable
private fun PrestamoCard(
    prestamo: Prestamo,
    oculto: Boolean,
    onAlternarSaldado: () -> Unit,
    onEliminar: () -> Unit
) {
    val esPrestamo = prestamo.tipo == TipoPrestamo.PRESTAMO

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
        )
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = prestamo.trabajadorNombre,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "${prestamo.tipo.texto} · ${prestamo.fecha}",
                        style = MaterialTheme.typography.bodySmall
                    )
                }

                Surface(
                    shape = MaterialTheme.shapes.small,
                    color = if (prestamo.saldada) {
                        MaterialTheme.colorScheme.secondaryContainer
                    } else if (esPrestamo) {
                        MaterialTheme.colorScheme.errorContainer
                    } else {
                        MaterialTheme.colorScheme.tertiaryContainer
                    }
                ) {
                    Text(
                        text = if (prestamo.saldada) "✅ Saldado" else "⏳ Pendiente",
                        style = MaterialTheme.typography.labelMedium,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            if (prestamo.motivo.isNotBlank()) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Motivo: ${prestamo.motivo}",
                    style = MaterialTheme.typography.bodySmall
                )
            }

            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = textoMonto(prestamo.monto, oculto),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = if (esPrestamo) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                TextButton(onClick = onAlternarSaldado) {
                    Text(if (prestamo.saldada) "Marcar pendiente" else "Marcar saldado")
                }
                TextButton(onClick = onEliminar) {
                    Text("🗑️", color = MaterialTheme.colorScheme.error)
                }
            }
        }
    }
}

@Composable
private fun ReportePagoCard(
    reporte: ReportePago,
    oculto: Boolean
) {
    val detalleTiempo = if (reporte.minutosSueltosPagados > 0) {
        "${reporte.diasPagados} día(s) y ${formatearMinutos(reporte.minutosSueltosPagados)}"
    } else {
        "${reporte.diasPagados} día(s)"
    }

    Card(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = reporte.trabajadorNombre,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = "${reporte.fechaPago} · $detalleTiempo",
                    style = MaterialTheme.typography.bodySmall
                )
                Text(
                    text = "Método: ${reporte.metodoPago.texto}",
                    style = MaterialTheme.typography.bodySmall
                )
                Text(
                    text = textoMonto(reporte.montoPagado, oculto),
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Bold
                )
            }

            if (reporte.firmaPath.isNotBlank() && File(reporte.firmaPath).exists()) {
                AsyncImage(
                    model = File(reporte.firmaPath),
                    contentDescription = "Firma de ${reporte.trabajadorNombre}",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .size(width = 110.dp, height = 56.dp)
                        .background(Color.White)
                        .clip(MaterialTheme.shapes.small)
                )
            }
        }
    }
}

@Composable
private fun NuevoGastoDialog(
    onCerrar: () -> Unit,
    onGuardar: (concepto: String, monto: Double, fotoPath: String) -> Unit
) {
    val context = LocalContext.current
    var concepto by remember { mutableStateOf("") }
    var montoTexto by remember { mutableStateOf("") }
    var rutaFoto by remember { mutableStateOf("") }
    var rutaPendiente by remember { mutableStateOf("") }

    val launcherCamara = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { exito ->
        if (exito) {
            rutaFoto = rutaPendiente
        }
    }

    val launcherPermiso = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { concedido ->
        if (concedido) {
            runCatching {
                val (ruta, uri) = FotoHelper.crearArchivoFoto(context, "GASTO")
                rutaPendiente = ruta
                launcherCamara.launch(uri)
            }
        }
    }

    val monto = montoTexto.toDoubleOrNull() ?: 0.0
    val valido = concepto.isNotBlank() && monto > 0.0

    AlertDialog(
        onDismissRequest = onCerrar,
        title = { Text("Registrar gasto") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = concepto,
                    onValueChange = { concepto = it },
                    label = { Text("Concepto (ej: Paja toquilla, hilos)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = montoTexto,
                    onValueChange = { montoTexto = it.filter { c -> c.isDigit() } },
                    label = { Text("Monto en pesos") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedButton(
                    onClick = {
                        val tienePermiso = ContextCompat.checkSelfPermission(
                            context,
                            Manifest.permission.CAMERA
                        ) == PackageManager.PERMISSION_GRANTED
                        if (tienePermiso) {
                            runCatching {
                                val (ruta, uri) = FotoHelper.crearArchivoFoto(context, "GASTO")
                                rutaPendiente = ruta
                                launcherCamara.launch(uri)
                            }
                        } else {
                            launcherPermiso.launch(Manifest.permission.CAMERA)
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(if (rutaFoto.isBlank()) "📷 Foto del recibo (opcional)" else "✅ Recibo adjunto")
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onGuardar(concepto.trim(), monto, rutaFoto) },
                enabled = valido
            ) {
                Text("Guardar")
            }
        },
        dismissButton = {
            TextButton(onClick = onCerrar) {
                Text("Cancelar")
            }
        }
    )
}

@Composable
private fun NuevoPrestamoDialog(
    trabajadores: List<Trabajador>,
    onCerrar: () -> Unit,
    onGuardar: (trabajadorId: Int, tipo: TipoPrestamo, monto: Double, motivo: String) -> Unit
) {
    var trabajadorSeleccionadoId by remember { mutableStateOf(trabajadores.first().id) }
    var tipoSeleccionado by remember { mutableStateOf(TipoPrestamo.PRESTAMO) }
    var montoTexto by remember { mutableStateOf("") }
    var motivo by remember { mutableStateOf("") }

    val monto = montoTexto.toDoubleOrNull() ?: 0.0
    val valido = monto > 0.0

    AlertDialog(
        onDismissRequest = onCerrar,
        title = { Text("Registrar préstamo o deuda") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("Trabajador:", style = MaterialTheme.typography.labelLarge)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(trabajadores, key = { it.id }) { t ->
                        FilterChip(
                            selected = t.id == trabajadorSeleccionadoId,
                            onClick = { trabajadorSeleccionadoId = t.id },
                            label = { Text(t.nombre) }
                        )
                    }
                }

                Text("Tipo de movimiento:", style = MaterialTheme.typography.labelLarge)
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    TipoPrestamo.entries.forEach { tipo ->
                        FilterChip(
                            selected = tipo == tipoSeleccionado,
                            onClick = { tipoSeleccionado = tipo },
                            label = { Text(tipo.texto) }
                        )
                    }
                }

                OutlinedTextField(
                    value = montoTexto,
                    onValueChange = { montoTexto = it.filter { c -> c.isDigit() } },
                    label = { Text("Monto en pesos") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = motivo,
                    onValueChange = { motivo = it },
                    label = { Text("Motivo o nota (opcional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onGuardar(trabajadorSeleccionadoId, tipoSeleccionado, monto, motivo)
                },
                enabled = valido
            ) {
                Text("Guardar")
            }
        },
        dismissButton = {
            TextButton(onClick = onCerrar) {
                Text("Cancelar")
            }
        }
    )
}

@Composable
private fun LiquidarNominaDialog(
    trabajador: Trabajador,
    saldoPrestamo: Double,
    onCerrar: () -> Unit,
    onConfirmar: (metodo: MetodoPago, firmaPath: String) -> Unit
) {
    val context = LocalContext.current
    var metodoSeleccionado by remember { mutableStateOf(MetodoPago.EFECTIVO) }
    val trazos = remember { mutableStateListOf<List<Offset>>() }
    var canvasSize by remember { mutableStateOf(IntSize(600, 300)) }

    AlertDialog(
        onDismissRequest = onCerrar,
        title = { Text("Liquidar nómina · ${trabajador.nombre}") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "Tiempo: ${trabajador.diasDisponibles} día(s) y ${formatearMinutos(trabajador.minutosSobrantes)}",
                    style = MaterialTheme.typography.bodyMedium
                )
                Text(
                    text = "Total a pagar: ${formatoPrecio(trabajador.totalAcumulado)}",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )

                if (saldoPrestamo != 0.0) {
                    val notaSaldo = if (saldoPrestamo > 0) {
                        "⚠️ Nota: ${trabajador.nombre} tiene un préstamo pendiente de ${formatoPrecio(saldoPrestamo)}."
                    } else {
                        "ℹ️ Nota: Le debes ${formatoPrecio(abs(saldoPrestamo))} a ${trabajador.nombre}."
                    }
                    Text(
                        text = notaSaldo,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (saldoPrestamo > 0) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.tertiary
                    )
                }

                Text("Método de pago:", style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    MetodoPago.entries.forEach { metodo ->
                        FilterChip(
                            selected = metodo == metodoSeleccionado,
                            onClick = { metodoSeleccionado = metodo },
                            label = { Text(metodo.texto) }
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Firma del trabajador:", style = MaterialTheme.typography.labelLarge)
                    TextButton(onClick = { trazos.clear() }) {
                        Text("Limpiar")
                    }
                }

                FirmaCanvas(
                    trazos = trazos,
                    onTamano = { canvasSize = it },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(140.dp)
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val rutaFirma = runCatching {
                        val w = if (canvasSize.width > 0) canvasSize.width else 600
                        val h = if (canvasSize.height > 0) canvasSize.height else 300
                        val bitmap = crearBitmapFirma(trazos, w, h)
                        val dir = File(context.filesDir, "firmas").apply { mkdirs() }
                        val archivo = File(dir, "firma_${trabajador.id}_${System.currentTimeMillis()}.png")
                        FileOutputStream(archivo).use { out ->
                            bitmap.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, out)
                        }
                        archivo.absolutePath
                    }.getOrDefault("")
                    onConfirmar(metodoSeleccionado, rutaFirma)
                },
                enabled = trazos.isNotEmpty()
            ) {
                Text("Confirmar pago")
            }
        },
        dismissButton = {
            TextButton(onClick = onCerrar) {
                Text("Cancelar")
            }
        }
    )
}