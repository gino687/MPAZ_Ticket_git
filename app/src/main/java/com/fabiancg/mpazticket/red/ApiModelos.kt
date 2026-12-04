package com.fabiancg.mpazticket.red

import com.fabiancg.mpazticket.Categoria
import com.fabiancg.mpazticket.Estado
import com.fabiancg.mpazticket.Prioridad
import com.fabiancg.mpazticket.Rol
import com.fabiancg.mpazticket.Usuario

// Objetos que viajan por la API REST. Los tickets usan directamente el modelo Ticket (mismos nombres de campos).

data class LoginSolicitud(val usuario: String, val clave: String)

/** Usuario como lo entrega el servidor: sin clave. */
data class UsuarioDto(val id: Int, val nombre: String, val cargo: String, val rol: Rol, val usuario: String) {
    fun aUsuario() = Usuario(id, nombre, cargo, rol, usuario, "")
}

data class SesionDto(val token: String, val usuario: UsuarioDto)

/** Usuario de la base local (Room) que se sube al servidor al migrar. */
data class UsuarioImportar(
    val id: Int, val nombre: String, val cargo: String, val rol: Rol, val usuario: String, val clave: String
)

data class ResultadoImportacion(val importados: Int, val omitidos: Int, val detalle: List<String>)

data class SolicitudCrear(
    val titulo: String, val descripcion: String, val categoria: Categoria,
    val subcategoria: String, val ubicacion: String, val fotos: List<String>
)

data class SolicitudPrioridad(val categoria: Categoria, val prioridad: Prioridad)
data class SolicitudAsignacion(val responsableId: Int)
data class SolicitudEstado(val estado: Estado)
data class SolicitudComentario(val texto: String)
data class SolicitudAvance(val acciones: String, val materiales: String)
data class SolicitudEvidencia(val ref: String)

data class RefArchivo(val ref: String)
