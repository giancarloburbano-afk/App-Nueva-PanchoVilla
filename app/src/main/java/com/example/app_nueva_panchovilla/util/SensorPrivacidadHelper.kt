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
    val callbackActual by rememberUpdatedState(onCambioProximidad)

    DisposableEffect(activo, context) {
        if (!activo) {
            onDispose { }
        } else {
            val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
            val sensorProximidad = sensorManager.getDefaultSensor(Sensor.TYPE_PROXIMITY)
            val sensorLuz = sensorManager.getDefaultSensor(Sensor.TYPE_LIGHT)

            var cercaPorProximidad = false
            var tapadoPorLuz = false
            var huboLuzAmbiente = false
            var ultimoEstado = false

            fun notificarSiCambio() {
                val nuevoEstado = cercaPorProximidad || tapadoPorLuz
                if (nuevoEstado != ultimoEstado) {
                    ultimoEstado = nuevoEstado
                    callbackActual(nuevoEstado)
                }
            }

            val listener = object : SensorEventListener {
                override fun onSensorChanged(event: SensorEvent) {
                    when (event.sensor.type) {
                        Sensor.TYPE_PROXIMITY -> {
                            val distancia = event.values.firstOrNull() ?: return
                            val max = event.sensor.maximumRange
                            cercaPorProximidad = if (max > 0f) {
                                distancia < minOf(max, 5f)
                            } else {
                                distancia == 0f
                            }
                            notificarSiCambio()
                        }

                        Sensor.TYPE_LIGHT -> {
                            val lux = event.values.firstOrNull() ?: return
                            if (lux >= 15f) {
                                huboLuzAmbiente = true
                                tapadoPorLuz = false
                                notificarSiCambio()
                            } else if (lux <= 3f && huboLuzAmbiente) {
                                tapadoPorLuz = true
                                notificarSiCambio()
                            } else if (lux >= 8f && tapadoPorLuz) {
                                tapadoPorLuz = false
                                notificarSiCambio()
                            }
                        }
                    }
                }

                override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
            }

            sensorProximidad?.let {
                sensorManager.registerListener(listener, it, SensorManager.SENSOR_DELAY_UI)
            }
            sensorLuz?.let {
                sensorManager.registerListener(listener, it, SensorManager.SENSOR_DELAY_UI)
            }

            onDispose {
                sensorManager.unregisterListener(listener)
            }
        }
    }
}