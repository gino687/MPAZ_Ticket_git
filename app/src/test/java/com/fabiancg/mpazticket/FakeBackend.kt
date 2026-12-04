package com.fabiancg.mpazticket

import com.fabiancg.mpazticket.red.ArchivosApi
import com.fabiancg.mpazticket.red.LoginSolicitud
import com.fabiancg.mpazticket.red.RefArchivo
import com.fabiancg.mpazticket.red.ResultadoImportacion
import com.fabiancg.mpazticket.red.SesionDto
import com.fabiancg.mpazticket.red.SolicitudAsignacion
import com.fabiancg.mpazticket.red.SolicitudAvance
import com.fabiancg.mpazticket.red.SolicitudComentario
import com.fabiancg.mpazticket.red.SolicitudCrear
import com.fabiancg.mpazticket.red.SolicitudEstado
import com.fabiancg.mpazticket.red.SolicitudEvidencia
import com.fabiancg.mpazticket.red.SolicitudPrioridad
import com.fabiancg.mpazticket.red.TicketsApi
import com.fabiancg.mpazticket.red.UsuarioDto
import com.fabiancg.mpazticket.red.UsuarioImportar
import com.fabiancg.mpazticket.red.UsuariosApi
import okhttp3.RequestBody
import okhttp3.ResponseBody
import okhttp3.ResponseBody.Companion.toResponseBody
import retrofit2.HttpException
import retrofit2.Response

/**
 * Servidor falso en memoria que reemplaza a los microservicios en las pruebas (sin internet).
 * Solo devuelve el ticket modificado: las reglas reales de negocio y de permisos se prueban en el backend (mvn test).
 * Si se asigna [error], TODAS las llamadas fallan con ese error (sirve para simular que no hay conexión).
 */
class FakeBackend : UsuariosApi, TicketsApi, ArchivosApi {
    val usuariosBd = mutableListOf(
        UsuarioDto(1, "Ana Rojas", "Profesora", Rol.SOLICITANTE, "ana"),
        UsuarioDto(2, "Luis Soto", "Secretario", Rol.SOLICITANTE, "luis"),
        UsuarioDto(3, "Carla Muñoz", "Encargada de TI", Rol.ADMINISTRADOR, "admin"),
        UsuarioDto(4, "Pedro Díaz", "Auxiliar de mantención", Rol.RESPONSABLE, "pedro"),
        UsuarioDto(5, "Marta Vega", "Técnico de TI", Rol.RESPONSABLE, "tecnico")
    )
    val ticketsBd = mutableListOf(
        Ticket(1, "MPAZ-0001", "Proyector no enciende", "El proyector no enciende desde el lunes.",
            Categoria.TECNOLOGIA, "Proyector", "Sala de clases", emptyList(), 1, 1000L),
        Ticket(2, "MPAZ-0002", "Sillas con patas sueltas", "Dos sillas inestables en la zona de lectura.",
            Categoria.MOBILIARIO, "Sillas", "Biblioteca", emptyList(), 2, 2000L,
            prioridad = Prioridad.MEDIA, estado = Estado.ASIGNADO, asignadoA = 4),
        Ticket(3, "MPAZ-0003", "Filtración de agua", "Gotea agua desde el techo del baño.",
            Categoria.INFRAESTRUCTURA, "Plomería / baños", "Baños", emptyList(), 1, 3000L,
            prioridad = Prioridad.ALTA, estado = Estado.EN_PROCESO, asignadoA = 4)
    )
    var error: Exception? = null
    var archivosSubidos = 0
    private var actual: UsuarioDto? = null

    private fun fallar() { error?.let { throw it } }

    private fun modificar(id: Int, cambio: (Ticket) -> Ticket): Ticket {
        fallar()
        val i = ticketsBd.indexOfFirst { it.id == id }
        val nuevo = cambio(ticketsBd[i])
        ticketsBd[i] = nuevo
        return nuevo
    }

    // ---- usuarios
    override suspend fun login(datos: LoginSolicitud): SesionDto {
        fallar()
        val u = usuariosBd.firstOrNull { it.usuario == datos.usuario }
        if (u == null || datos.clave != "1234") throw HttpException(Response.error<Any>(401, "".toResponseBody(null)))
        actual = u
        return SesionDto("token-${u.usuario}", u)
    }

    override suspend fun usuarios(): List<UsuarioDto> { fallar(); return usuariosBd.toList() }
    override suspend fun importarUsuarios(lista: List<UsuarioImportar>): ResultadoImportacion { fallar(); return ResultadoImportacion(0, lista.size, emptyList()) }

    // ---- tickets
    override suspend fun listar(): List<Ticket> { fallar(); return ticketsBd.toList() }

    override suspend fun crear(datos: SolicitudCrear): Ticket {
        fallar()
        val id = (ticketsBd.maxOfOrNull { it.id } ?: 0) + 1
        val t = Ticket(id, "MPAZ-%04d".format(id), datos.titulo, datos.descripcion, datos.categoria, datos.subcategoria,
            datos.ubicacion, datos.fotos, actual?.id ?: 1, 5000L)
        ticketsBd.add(t)
        return t
    }

    override suspend fun priorizar(id: Int, datos: SolicitudPrioridad) = modificar(id) {
        it.copy(categoria = datos.categoria, prioridad = datos.prioridad,
            estado = if (it.estado == Estado.PENDIENTE) Estado.REVISADO else it.estado)
    }

    override suspend fun asignar(id: Int, datos: SolicitudAsignacion) =
        modificar(id) { it.copy(asignadoA = datos.responsableId, estado = Estado.ASIGNADO) }

    override suspend fun cambiarEstado(id: Int, datos: SolicitudEstado) = modificar(id) { it.copy(estado = datos.estado) }

    override suspend fun comentar(id: Int, datos: SolicitudComentario) = modificar(id) {
        it.copy(comentarios = it.comentarios + Comentario(actual?.nombre ?: "", actual?.rol ?: Rol.SOLICITANTE, datos.texto, 6000L))
    }

    override suspend fun registrarAvance(id: Int, datos: SolicitudAvance) =
        modificar(id) { it.copy(acciones = datos.acciones, materiales = datos.materiales) }

    override suspend fun agregarEvidencia(id: Int, datos: SolicitudEvidencia) =
        modificar(id) { it.copy(evidencia = it.evidencia + datos.ref) }

    override suspend fun importarTickets(lista: List<Ticket>): ResultadoImportacion { fallar(); return ResultadoImportacion(0, lista.size, emptyList()) }

    // ---- archivos
    override suspend fun subir(cuerpo: RequestBody): RefArchivo { fallar(); archivosSubidos++; return RefArchivo("archivo:$archivosSubidos") }
    override suspend fun descargar(id: Long): ResponseBody { fallar(); return ByteArray(0).toResponseBody(null) }
}
