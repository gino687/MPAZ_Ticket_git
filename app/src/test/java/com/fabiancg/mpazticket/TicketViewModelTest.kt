package com.fabiancg.mpazticket

import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.IOException

/**
 * Pruebas de TicketViewModel (una por función) con el servidor falso en memoria.
 * CÓMO VERIFICAR: en TicketViewModel.visibles cambie "it.solicitanteId == actual.id" por "true":
 * visiblesSolicitanteSoloVeSusTickets debe fallar. Revierta el cambio.
 */
class TicketViewModelTest {
    private lateinit var servidor: FakeBackend
    private lateinit var vm: TicketViewModel

    @Before fun preparar() {
        servidor = repoConBackend()
        vm = TicketViewModel()
    }

    private fun entrar(usuario: String) = runBlocking { vm.login(usuario, "1234") }

    /* Comprueba que un login correcto devuelva Correcto y deje al usuario con sesión iniciada. */
    @Test fun loginCorrectoDevuelveCorrectoYGuardaElUsuario() {
        assertEquals(ResultadoLogin.Correcto, entrar("admin"))
        assertNotNull(vm.usuario.value)
    }

    /* Comprueba que un login incorrecto devuelva Incorrecto y no deje sesión iniciada. */
    @Test fun loginIncorrectoDevuelveIncorrectoYNoGuardaUsuario() {
        assertEquals(ResultadoLogin.Incorrecto, runBlocking { vm.login("admin", "mala") })
        assertNull(vm.usuario.value)
    }

    /* Comprueba que, sin conexión, el login devuelva Fallo con el mensaje para el usuario. */
    @Test fun loginSinConexionDevuelveFalloConMensaje() {
        servidor.error = IOException("sin red")
        val r = runBlocking { vm.login("admin", "1234") }
        assertTrue(r is ResultadoLogin.Fallo && r.mensaje.startsWith("Sin conexión"))
    }

    /* Comprueba que cerrar sesión deje al ViewModel sin usuario. */
    @Test fun logoutBorraElUsuarioActual() {
        entrar("ana")
        vm.logout()
        assertNull(vm.usuario.value)
    }

    /* Comprueba que el administrador vea los 3 tickets. */
    @Test fun visiblesAdministradorVeTodosLosTickets() {
        entrar("admin")
        assertEquals(3, vm.visibles(vm.tickets.value).size)
    }

    /* Comprueba que un solicitante (Ana) vea solo los tickets que ella creó (el 1 y el 3). */
    @Test fun visiblesSolicitanteSoloVeSusTickets() {
        entrar("ana")
        assertEquals(listOf(1, 3), vm.visibles(vm.tickets.value).map { it.id })
    }

    /* Comprueba que un responsable (Pedro) vea solo los tickets asignados a él (el 2 y el 3). */
    @Test fun visiblesResponsableSoloVeLosAsignados() {
        entrar("pedro")
        assertEquals(listOf(2, 3), vm.visibles(vm.tickets.value).map { it.id })
    }

    /* Comprueba que, sin sesión iniciada, no se muestre ningún ticket. */
    @Test fun visiblesSinSesionDevuelveListaVacia() {
        assertTrue(vm.visibles(vm.tickets.value).isEmpty())
    }

    /* Comprueba que crear un ticket devuelva el código que asignó el servidor (MPAZ-0004). */
    @Test fun crearDevuelveElCodigoDelNuevoTicket() {
        entrar("ana")
        val codigo = runBlocking { vm.crear("Titulo", "Descripcion larga", Categoria.OTRA, "Otra", "Patio", emptyList()) }
        assertEquals("MPAZ-0004", codigo)
    }

    /* Comprueba que, si el servidor no responde, crear lance un error y mensajeDe lo explique. */
    @Test fun crearSinConexionLanzaErrorConMensaje() {
        entrar("ana")
        servidor.error = IOException("sin red")
        val e = runCatching { runBlocking { vm.crear("Titulo", "Descripcion larga", Categoria.OTRA, "Otra", "Patio", emptyList()) } }.exceptionOrNull()
        assertTrue(e != null && vm.mensajeDe(e).startsWith("Sin conexión"))
    }

    /* Comprueba que priorizar desde el ViewModel cambie la prioridad del ticket. */
    @Test fun priorizarActualizaLaPrioridadDelTicket() {
        entrar("admin")
        vm.priorizar(1, Categoria.TECNOLOGIA, Prioridad.ALTA)
        assertEquals(Prioridad.ALTA, ticketDe(1).prioridad)
    }

    /* Comprueba que asignar desde el ViewModel deje al responsable elegido en el ticket. */
    @Test fun asignarDejaAlResponsableEnElTicket() {
        entrar("admin")
        vm.asignar(1, usuarioDe(5))
        assertEquals(5, ticketDe(1).asignadoA)
    }

    /* Comprueba que cambiar el estado desde el ViewModel actualice el ticket. */
    @Test fun cambiarEstadoActualizaElEstadoDelTicket() {
        entrar("pedro")
        vm.cambiarEstado(3, Estado.SOLUCIONADO)
        assertEquals(Estado.SOLUCIONADO, ticketDe(3).estado)
    }

    /* Comprueba que el comentario se guarde con el texto y el nombre del usuario con sesión. */
    @Test fun comentarAgregaUnComentarioDelUsuarioActual() {
        entrar("ana")
        vm.comentar(1, "Hola")
        assertEquals("Hola", ticketDe(1).comentarios.single().texto)
        assertEquals("Ana Rojas", ticketDe(1).comentarios.single().autor)
    }

    /* Comprueba que registrar un avance guarde las acciones realizadas en el ticket. */
    @Test fun registrarAvanceGuardaLasAcciones() {
        entrar("pedro")
        vm.registrarAvance(2, "Reparé las patas", "")
        assertEquals("Reparé las patas", ticketDe(2).acciones)
    }

    /* Comprueba que la referencia de la foto de evidencia quede guardada en el ticket. */
    @Test fun agregarEvidenciaGuardaLaReferenciaDeLaFoto() {
        entrar("pedro")
        vm.agregarEvidencia(2, "archivo:5")
        assertEquals(listOf("archivo:5"), ticketDe(2).evidencia)
    }
}
