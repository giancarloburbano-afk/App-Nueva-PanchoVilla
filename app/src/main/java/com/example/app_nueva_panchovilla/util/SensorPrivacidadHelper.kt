package com.example.app_nueva_panchovilla.util

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.platform.LocalContext

@Composable
fun SensorProximidadListener(
    activo: Boolean,
    onCambioProximidad: (Boolean) -> Unit
) {
    val context = LocalContext.current
    val callbackActualizado by rememberUpdatedState(onCambioProximidad)

    DisposableEffect(context, activo) {
        if (!activo) {
            callbackActualizado(false)
            return@DisposableEffect onDispose { }
        }

        val sensorManager =
            context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
        val sensorProximidad: Sensor? =
            sensorManager.getDefaultSensor(Sensor.TYPE_PROXIMITY)

        if (sensorProximidad == null) {
            callbackActualizado(false)
            return@DisposableEffect onDispose { }
        }

        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent?) {
                val sensor = event?.sensor ?: return
                if (sensor.type != Sensor.TYPE_PROXIMITY) return
                val distancia = event.values.firstOrNull() ?: return
                val umbral = minOf(sensor.maximumRange, 5f)
                val estaCerca = distancia < umbral
                callbackActualizado(estaCerca)
            }

            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
        }

        sensorManager.registerListener(
            listener,
            sensorProximidad,
            SensorManager.SENSOR_DELAY_UI
        )

        onDispose {
            sensorManager.unregisterListener(listener)
        }
    }
}