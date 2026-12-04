package com.example.app_nueva_panchovilla.util

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.platform.LocalContext

/**
 * Escucha el sensor físico de proximidad del teléfono.
 * Cada vez que el usuario pasa la mano por encima del sensor,
 * ejecuta [onAlternarPrivacidad] para ocultar o mostrar los montos de dinero.
 */
@Composable
fun SensorProximidadListener(
    activo: Boolean = true,
    onAlternarPrivacidad: () -> Unit
) {
    val context = LocalContext.current

    DisposableEffect(activo) {
        if (!activo) {
            return@DisposableEffect onDispose {}
        }

        val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
        val proximitySensor = sensorManager.getDefaultSensor(Sensor.TYPE_PROXIMITY)

        if (proximitySensor == null) {
            return@DisposableEffect onDispose {}
        }

        var estabaCerca = false
        var ultimoCambio = 0L

        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent?) {
                if (event == null) return
                val distancia = event.values[0]
                val estaCerca = distancia < proximitySensor.maximumRange

                val ahora = System.currentTimeMillis()
                // Detecta el gesto de pasar la mano (con pausa de 800 ms para evitar doble disparo)
                if (estaCerca && !estabaCerca && (ahora - ultimoCambio > 800L)) {
                    ultimoCambio = ahora
                    onAlternarPrivacidad()
                }
                estabaCerca = estaCerca
            }

            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}
        }

        sensorManager.registerListener(listener, proximitySensor, SensorManager.SENSOR_DELAY_NORMAL)

        onDispose {
            sensorManager.unregisterListener(listener)
        }
    }
}