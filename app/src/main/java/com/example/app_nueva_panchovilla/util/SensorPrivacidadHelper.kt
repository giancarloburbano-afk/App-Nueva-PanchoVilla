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
 * Cuando detecta cercanía (estaCerca = true) oculta los precios automáticamente,
 * y al alejarte (estaCerca = false) vuelve a mostrarlos.
 */
@Composable
fun SensorProximidadListener(
    activo: Boolean = true,
    onCambioProximidad: (estaCerca: Boolean) -> Unit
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

        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent?) {
                if (event == null) return
                val distancia = event.values[0]
                val estaCerca = distancia < proximitySensor.maximumRange
                onCambioProximidad(estaCerca)
            }

            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}
        }

        sensorManager.registerListener(listener, proximitySensor, SensorManager.SENSOR_DELAY_NORMAL)

        onDispose {
            sensorManager.unregisterListener(listener)
        }
    }
}