package com.fabiancg.mpazticket

import com.fabiancg.mpazticket.red.SesionApi
import kotlinx.coroutines.runBlocking
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import retrofit2.HttpException
import retrofit2.Response
import java.io.IOException

/**
 * Pruebas de RepositorioTickets (cliente de los microservicios) con un servidor falso en memoria (FakeBackend).
 * Cada @Before parte con 5 usuarios (1 ana, 2 luis, 3 admin, 4 pedro, 5 tecnico) y 3 tickets en el "servidor".
 * Las reglas de negocio y los permisos ya no están en la app: se prueban en backend/tickets-service (mvn test).
 * CÓMO VERIFICAR: en RepositorioTickets.autenticar cambie "usuario.trim().lowercase()" por "usuario":
 * autenticarIgnoraMayusculasYEspacios debe fallar. Revierta el cambio.
 */
class RepositorioTicketsTest {
    private lateinit var servidor: FakeBackend

    @Before fun preparar() { servidor = repoConBackend() }

    private fun entrar(usuario: String) = runBlocking { RepositorioTickets.autenticar(usuario, "1234") }

    // ---------- sesión
    /* Comprueba que un login correcto devuelva al usuario con su rol. */
    @Test fun autenticarConDatosCorrectosDevuelveElUsuario() {
        assertEquals(Rol.ADMINISTRADOR, entrar("admin")?.rol)
    }

    /* Comprueba que, al entrar, se descarguen los usuarios y los tickets del servidor. */
    @Test fun autenticarCargaUsuariosYTicketsDelServidor() {
        entrar("ana")
        assertEquals(5, RepositorioTickets.usuarios.size)
        assertEquals(3, RepositorioTickets.tickets.value.size)
    }

    /* Comprueba que el token de sesión quede guardado para enviarlo en las siguientes peticiones. */
    @Test fun autenticarGuardaElTokenDeSesion() {
        entrar("ana")
        assertEquals("token-ana", SesionApi.token)
    }

    /* Comprueba que el login ignore mayúsculas y espacios sobrantes en el usuario. */
    @Test fun autenticarIgnoraMayusculasYEspacios() {
        assertNotNull(runBlocking { RepositorioTickets.autenticar("  ANA ", "1234") })
    }

    /* Comprueba que una clave incorrecta devuelva null y no deje sesión iniciada. */
    @Test fun autenticarConClaveIncorrectaDevuelveNulo() {
        assertNull(runBlocking { RepositorioTickets.autenticar("ana", "0000") })
        assertNull(SesionApi.token)
    }

    /* Comprueba que, sin conexión con el servidor, el login falle con un error de red. */
    @Test fun autenticarSinConexionLanzaErrorDeRed() {
        servidor.error = IOException("sin red")
        val fallo = runCatching { runBlocking { RepositorioTickets.autenticar("ana", "1234") } }.exceptionOrNull()
        assertTrue(fallo is IOException)
    }

    /* Comprueba que cerrar sesión borre el token y los tickets de la memoria. */
    @Test fun cerrarSesionBorraElTokenYLosTickets() {
        entrar("ana")
        RepositorioTickets.cerrarSesion()
        assertNull(SesionApi.token)
        assertTrue(RepositorioTickets.tickets.value.isEmpty())
    }

    /* Comprueba que se encuentre un usuario por su id y que un id nulo devuelva null. */
    @Test fun usuarioBuscaPorIdYAceptaNulo() {
        entrar("ana")
        assertEquals("Ana Rojas", RepositorioTickets.usuario(1)?.nombre)
        assertNull(RepositorioTickets.usuario(null))
    }

    /* Comprueba que refrescar traiga los cambios hechos por otros dispositivos. */
    @Test fun refrescarTraeLosCambiosDelServidor() {
        entrar("admin")
        servidor.ticketsBd.add(ticketDe(1).copy(id = 9, codigo = "MPAZ-0009"))
        runBlocking { RepositorioTickets.refrescar() }
        assertEquals(4, RepositorioTickets.tickets.value.size)
    }

    // ---------- operaciones
    /* Comprueba que crear envíe el ticket al servidor y lo agregue a la lista con el código que este asigna. */
    @Test fun crearEnviaElTicketYLoAgregaALaLista() {
        entrar("ana")
        val t = runBlocking { RepositorioTickets.crear("Titulo", "Descripcion larga", Categoria.OTRA, "Otra", "Patio", emptyList()) }
        assertEquals("MPAZ-0004", t.codigo)
        assertEquals(4, RepositorioTickets.tickets.value.size)
        assertEquals(4, servidor.ticketsBd.size)
    }

    /* Comprueba que priorizar reemplace el ticket con la respuesta del servidor. */
    @Test fun priorizarReemplazaElTicketConLaRespuestaDelServidor() {
        entrar("admin")
        RepositorioTickets.priorizar(1, Categoria.TECNOLOGIA, Prioridad.URGENTE)
        assertEquals(Prioridad.URGENTE, ticketDe(1).prioridad)
        assertEquals(Estado.REVISADO, ticketDe(1).estado)
    }

    /* Comprueba que asignar deje al responsable elegido en el ticket. */
    @Test fun asignarDejaAlResponsableEnElTicket() {
        entrar("admin")
        RepositorioTickets.asignar(1, usuarioDe(5))
        assertEquals(5, ticketDe(1).asignadoA)
    }

    /* Comprueba que cambiar el estado actualice el ticket. */
    @Test fun cambiarEstadoActualizaElTicket() {
        entrar("pedro")
        RepositorioTickets.cambiarEstado(3, Estado.SOLUCIONADO)
        assertEquals(Estado.SOLUCIONADO, ticketDe(3).estado)
    }

    /* Comprueba que un comentario nuevo aparezca en el ticket. */
    @Test fun comentarAgregaElComentario() {
        entrar("ana")
        RepositorioTickets.comentar(1, "Hola")
        assertEquals("Hola", ticketDe(1).comentarios.single().texto)
    }

    /* Comprueba que registrar un avance guarde las acciones y los materiales. */
    @Test fun registrarAvanceGuardaAccionesYMateriales() {
        entrar("pedro")
        RepositorioTickets.registrarAvance(3, "Cambié la llave", "Sellante")
        assertEquals("Cambié la llave", ticketDe(3).acciones)
        assertEquals("Sellante", ticketDe(3).materiales)
    }

    /* Comprueba que una evidencia que ya es una referencia del servidor se agregue sin volver a subirla. */
    @Test fun agregarEvidenciaConReferenciaNoSubeLaFoto() {
        entrar("pedro")
        RepositorioTickets.agregarEvidencia(3, "archivo:77")
        assertEquals(listOf("archivo:77"), ticketDe(3).evidencia)
        assertEquals(0, servidor.archivosSubidos)
    }

    // ---------- errores
    /* Comprueba que, si el servidor falla, se avise al usuario y la lista no cambie. */
    @Test fun unErrorDelServidorAvisaYNoCambiaLosTickets() {
        entrar("admin")
        servidor.error = IOException("sin red")
        RepositorioTickets.priorizar(1, Categoria.TECNOLOGIA, Prioridad.URGENTE)
        assertTrue(RepositorioTickets.ultimoAviso!!.startsWith("Sin conexión"))
        assertEquals(Prioridad.SIN_DEFINIR, ticketDe(1).prioridad)
    }

    /* Comprueba que el mensaje de error del servidor (por ejemplo un permiso denegado) se muestre tal cual. */
    @Test fun mensajeDeUsaElTextoQueEnviaElServidor() {
        val cuerpo = """{"message":"Su rol no permite esta operacion"}""".toResponseBody("application/json".toMediaType())
        val e = HttpException(Response.error<Any>(403, cuerpo))
        assertEquals("Su rol no permite esta operacion", RepositorioTickets.mensajeDe(e))
    }

    /* Comprueba que una sesión vencida (401) pida volver a ingresar. */
    @Test fun mensajeDeSesionVencidaPideVolverAIngresar() {
        val e = HttpException(Response.error<Any>(401, "".toResponseBody(null)))
        assertTrue(RepositorioTickets.mensajeDe(e).startsWith("Su sesión venció"))
    }
}
