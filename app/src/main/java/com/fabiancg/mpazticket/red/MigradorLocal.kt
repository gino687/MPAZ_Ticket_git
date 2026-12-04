package com.fabiancg.mpazticket.red

import android.content.Context
import com.fabiancg.mpazticket.BaseDatos
import com.fabiancg.mpazticket.aModelo
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.IOException

/**
 * Migración de los datos que ya existían en el teléfono (base local Room "mpaz_ticket.db") al servidor.
 *
 * - Se ejecuta sola, una vez, cuando un ADMINISTRADOR inicia sesión en un teléfono que tiene datos locales.
 * - Conserva ids, códigos, fechas, comentarios, historial y relaciones (solicitante y responsable).
 * - Las fotos se suben al servidor y se reemplaza su ruta por la referencia "archivo:<id>".
 * - NO borra nada: el archivo local queda intacto y el servidor omite lo que ya existe (se puede repetir sin duplicar).
 * - Si falla (sin internet, etc.) no se marca como hecha y se reintenta en el siguiente inicio de sesión.
 */
object MigradorLocal {
    private const val PREFS = "mpaz_migracion"
    private const val CLAVE = "migrado_v1"

    /** Devuelve el mensaje de resultado, o null si no había nada que migrar. */
    suspend fun ejecutar(contexto: Context, apis: Apis): String? {
        val prefs = contexto.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        if (prefs.getBoolean(CLAVE, false)) return null
        if (!contexto.getDatabasePath("mpaz_ticket.db").exists()) { marcar(prefs); return null }

        val dao = BaseDatos.obtener(contexto).ticketDao()
        val (usuarios, tickets) = withContext(Dispatchers.IO) {
            val us = dao.usuarios().map { it.aModelo() }
            val cs = dao.comentarios()
            val es = dao.eventos()
            us to dao.tickets().map { t -> t.aModelo(cs.filter { it.ticketId == t.id }, es.filter { it.ticketId == t.id }) }
        }
        if (usuarios.isEmpty() && tickets.isEmpty()) { marcar(prefs); return null }

        val conFotos = tickets.map { t ->
            t.copy(
                fotos = t.fotos.map { subirOConservar(apis, it) },
                evidencia = t.evidencia.map { subirOConservar(apis, it) }
            )
        }
        val ru = apis.usuarios.importarUsuarios(usuarios.map { UsuarioImportar(it.id, it.nombre, it.cargo, it.rol, it.usuario, it.clave) })
        val rt = apis.tickets.importarTickets(conFotos)
        marcar(prefs)
        return "Datos locales migrados al servidor: ${rt.importados} tickets y ${ru.importados} usuarios " +
                "(ya existían: ${rt.omitidos} tickets y ${ru.omitidos} usuarios)."
    }

    private fun marcar(prefs: android.content.SharedPreferences) = prefs.edit().putBoolean(CLAVE, true).apply()

    /** Si la foto local ya no existe se conserva su ruta original: el ticket no se pierde. */
    private suspend fun subirOConservar(apis: Apis, ruta: String): String =
        try { FotosRemotas.subir(apis.archivos, ruta) } catch (e: CancellationException) { throw e } catch (e: IOException) { ruta }
}
