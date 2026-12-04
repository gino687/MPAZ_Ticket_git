package com.fabiancg.mpazticket

import androidx.lifecycle.ViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/** Resultado de intentar iniciar sesión en el servidor. */
sealed interface ResultadoLogin {
    data object Correcto : ResultadoLogin
    data object Incorrecto : ResultadoLogin
    data class Fallo(val mensaje: String) : ResultadoLogin
}

class TicketViewModel : ViewModel() {
    private val repo = RepositorioTickets
    private val _usuario = MutableStateFlow<Usuario?>(null)
    val usuario: StateFlow<Usuario?> = _usuario
    val tickets: StateFlow<List<Ticket>> = repo.tickets

    /** Inicia sesión en el servidor (usuarios-service). Descarga también los tickets. */
    suspend fun login(usuario: String, clave: String): ResultadoLogin = try {
        val u = repo.autenticar(usuario, clave)
        if (u == null) ResultadoLogin.Incorrecto else { _usuario.value = u; ResultadoLogin.Correcto }
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        ResultadoLogin.Fallo(repo.mensajeDe(e))
    }

    fun logout() {
        _usuario.value = null
        repo.cerrarSesion()
    }

    /** Cada perfil ve solo lo que le corresponde (el servidor además solo entrega lo permitido). */
    fun visibles(lista: List<Ticket>): List<Ticket> {
        val actual = _usuario.value ?: return emptyList()
        return when (actual.rol) {
            Rol.ADMINISTRADOR -> lista
            Rol.SOLICITANTE -> lista.filter { it.solicitanteId == actual.id }
            Rol.RESPONSABLE -> lista.filter { it.asignadoA == actual.id }
        }
    }

    /** Crea el ticket en el servidor y devuelve su código. Lanza excepción si falla (usar [mensajeDe]). */
    suspend fun crear(titulo: String, desc: String, cat: Categoria, sub: String, ubic: String, fotos: List<String>): String =
        repo.crear(titulo, desc, cat, sub, ubic, fotos).codigo

    fun mensajeDe(e: Throwable): String = repo.mensajeDe(e)

    fun priorizar(id: Int, cat: Categoria, prio: Prioridad) = repo.priorizar(id, cat, prio)
    fun asignar(id: Int, resp: Usuario) = repo.asignar(id, resp)
    fun cambiarEstado(id: Int, estado: Estado) = repo.cambiarEstado(id, estado)
    fun comentar(id: Int, texto: String) = repo.comentar(id, texto)
    fun registrarAvance(id: Int, acciones: String, materiales: String) = repo.registrarAvance(id, acciones, materiales)
    fun agregarEvidencia(id: Int, ruta: String) = repo.agregarEvidencia(id, ruta)
}
