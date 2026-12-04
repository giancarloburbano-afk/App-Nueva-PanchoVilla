package com.example.app_nueva_panchovilla.ui.components

import android.graphics.Bitmap
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp

private const val GROSOR_TRAZO = 6f

private fun DrawScope.dibujarTrazo(puntos: List<Offset>) {
    if (puntos.size < 2) return
    val path = Path().apply {
        moveTo(puntos.first().x, puntos.first().y)
        for (i in 1 until puntos.size) {
            lineTo(puntos[i].x, puntos[i].y)
        }
    }
    drawPath(
        path = path,
        color = Color.Black,
        style = Stroke(
            width = GROSOR_TRAZO,
            cap = StrokeCap.Round,
            join = StrokeJoin.Round
        )
    )
}

/**
 * Cuadro de firma: el usuario dibuja con el dedo.
 * Los trazos quedan en [trazos]; [onTamano] informa el tamaño real del cuadro
 * para poder convertir la firma a imagen.
 */
@Composable
fun FirmaCanvas(
    trazos: SnapshotStateList<List<Offset>>,
    onTamano: (IntSize) -> Unit,
    modifier: Modifier = Modifier
) {
    var trazoActual by remember { mutableStateOf<List<Offset>>(emptyList()) }

    Canvas(
        modifier = modifier
            .background(Color.White)
            .border(1.dp, MaterialTheme.colorScheme.outline)
            .onSizeChanged(onTamano)
            .pointerInput(Unit) {
                detectDragGestures(
                    onDragStart = { inicio -> trazoActual = listOf(inicio) },
                    onDrag = { cambio, _ -> trazoActual = trazoActual + cambio.position },
                    onDragEnd = {
                        if (trazoActual.size >= 2) trazos.add(trazoActual)
                        trazoActual = emptyList()
                    },
                    onDragCancel = { trazoActual = emptyList() }
                )
            }
    ) {
        trazos.forEach { dibujarTrazo(it) }
        dibujarTrazo(trazoActual)
    }
}

/** Convierte los trazos de la firma en una imagen (fondo blanco, trazo negro). */
fun crearBitmapFirma(trazos: List<List<Offset>>, ancho: Int, alto: Int): Bitmap {
    val bitmap = Bitmap.createBitmap(
        ancho.coerceAtLeast(1),
        alto.coerceAtLeast(1),
        Bitmap.Config.ARGB_8888
    )
    val canvas = android.graphics.Canvas(bitmap)
    canvas.drawColor(android.graphics.Color.WHITE)

    val pincel = android.graphics.Paint().apply {
        color = android.graphics.Color.BLACK
        strokeWidth = GROSOR_TRAZO
        style = android.graphics.Paint.Style.STROKE
        strokeCap = android.graphics.Paint.Cap.ROUND
        strokeJoin = android.graphics.Paint.Join.ROUND
        isAntiAlias = true
    }

    trazos.forEach { puntos ->
        if (puntos.size >= 2) {
            val path = android.graphics.Path()
            path.moveTo(puntos.first().x, puntos.first().y)
            for (i in 1 until puntos.size) {
                path.lineTo(puntos[i].x, puntos[i].y)
            }
            canvas.drawPath(path, pincel)
        }
    }
    return bitmap
}