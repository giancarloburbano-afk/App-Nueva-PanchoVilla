package com.example.app_nueva_panchovilla.util

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.app_nueva_panchovilla.MainActivity
import com.example.app_nueva_panchovilla.R

object NotificacionClimaHelper {

    private const val CANAL_ID = "clima_panchovilla"
    private const val CANAL_NOMBRE = "Alertas de clima del taller"
    private const val NOTIFICACION_ID = 1001

    /** Crea el canal de notificaciones en Android 8.0+ (es seguro llamarlo varias veces). */
    fun crearCanal(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val canal = NotificationChannel(
                CANAL_ID,
                CANAL_NOMBRE,
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Avisa al empresario cuando hay lluvia en Pereira para proteger los sombreros."
            }
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            manager.createNotificationChannel(canal)
        }
    }

    /** Verifica si la app tiene permiso para mostrar notificaciones (obligatorio en Android 13+). */
    fun tienePermiso(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    /** Muestra la notificación de alerta de lluvia en la barra del teléfono. */
    fun mostrarAlertaLluvia(context: Context, temperatura: Double, lluviaMm: Double) {
        crearCanal(context)
        if (!tienePermiso(context)) return

        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            0,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val detalleLluvia = if (lluviaMm > 0.0) " ($lluviaMm mm)" else ""
        val texto = "Alerta de lluvia$detalleLluvia · ${temperatura}°C en Pereira: entra los sombreros que estén secándose y protege los envíos."

        val notificacion = NotificationCompat.Builder(context, CANAL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle("🌧️ ¡Lluvia detectada en el taller!")
            .setContentText("Entra los sombreros que estén secándose y protege los envíos.")
            .setStyle(NotificationCompat.BigTextStyle().bigText(texto))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .build()

        NotificationManagerCompat.from(context).notify(NOTIFICACION_ID, notificacion)
    }
}