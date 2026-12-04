package com.example.app_nueva_panchovilla.util

import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import androidx.core.content.FileProvider
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object FotoHelper {

    /**
     * Crea un archivo de imagen permanente dentro de files/fotos/
     * y devuelve el Par (rutaAbsoluta, Uri del FileProvider) para abrir la cámara.
     */
    fun crearArchivoFoto(context: Context, prefijo: String = "IMG"): Pair<String, Uri> {
        val carpetaFotos = File(context.filesDir, "fotos")
        if (!carpetaFotos.exists()) {
            carpetaFotos.mkdirs()
        }

        val timestamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(Date())
        val archivo = File(carpetaFotos, "${prefijo}_${timestamp}.jpg")

        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            archivo
        )

        return Pair(archivo.absolutePath, uri)
    }

    /**
     * Guarda un Bitmap (por ejemplo, la firma digital de nómina) como archivo PNG
     * permanente y devuelve su ruta absoluta.
     */
    fun guardarBitmapComoArchivo(context: Context, bitmap: Bitmap, prefijo: String = "FIRMA"): String {
        val carpetaFotos = File(context.filesDir, "fotos")
        if (!carpetaFotos.exists()) {
            carpetaFotos.mkdirs()
        }

        val timestamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(Date())
        val archivo = File(carpetaFotos, "${prefijo}_${timestamp}.png")

        FileOutputStream(archivo).use { out ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
        }

        return archivo.absolutePath
    }
}