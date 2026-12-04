package com.fabiancg.mpazticket.red

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.IOException

/**
 * Las fotos ya no quedan solo en el teléfono: se suben al servidor y en el ticket se guarda la referencia
 * "archivo:<id>". Una foto recién tomada todavía es una ruta local ("/data/.../foto_123.jpg").
 */
object FotosRemotas {
    private const val PREFIJO = "archivo:"
    private const val MAX_LADO = 1600

    fun esReferencia(ruta: String) = ruta.startsWith(PREFIJO)

    /** Sube la foto (reducida a 1600 px, JPEG 85 %) y devuelve su referencia. Si ya es una referencia, la devuelve igual. */
    suspend fun subir(api: ArchivosApi, ruta: String): String = withContext(Dispatchers.IO) {
        if (esReferencia(ruta)) return@withContext ruta
        val archivo = File(ruta)
        if (!archivo.exists()) throw IOException("No se encontró la foto $ruta")
        api.subir(comprimir(archivo).toRequestBody("image/jpeg".toMediaType())).ref
    }

    /** Devuelve el archivo para mostrar la foto: local tal cual, o descargado (y guardado en caché) si es del servidor. */
    suspend fun archivoLocal(contexto: Context?, api: ArchivosApi?, ref: String): File? = withContext(Dispatchers.IO) {
        if (!esReferencia(ref)) return@withContext File(ref).takeIf { it.exists() }
        val id = ref.removePrefix(PREFIJO).toLongOrNull() ?: return@withContext null
        if (contexto == null) return@withContext null
        val cache = File(contexto.cacheDir, "foto_$id.jpg")
        if (cache.exists()) return@withContext cache
        if (api == null) return@withContext null
        try {
            api.descargar(id).use { cuerpo -> cache.outputStream().use { cuerpo.byteStream().copyTo(it) } }
            cache
        } catch (e: CancellationException) {
            cache.delete(); throw e
        } catch (e: Exception) {
            cache.delete(); null
        }
    }

    private fun comprimir(archivo: File): ByteArray {
        val medidas = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(archivo.path, medidas)
        var muestreo = 1
        while (maxOf(medidas.outWidth, medidas.outHeight) / muestreo > MAX_LADO) muestreo *= 2
        val bmp = BitmapFactory.decodeFile(archivo.path, BitmapFactory.Options().apply { inSampleSize = muestreo })
            ?: return archivo.readBytes()
        return ByteArrayOutputStream().also { bmp.compress(Bitmap.CompressFormat.JPEG, 85, it) }.toByteArray()
    }
}
