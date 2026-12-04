package com.fabiancg.mpazticket

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/**
 * Pruebas de TicketViewModel (una por función). Usan el repositorio con FakeTicketDao.
 * CÓMO VERIFICAR: en TicketViewModel.visibles cambie "it.solicitanteId == actual.id" por "true":
 * visiblesSolicitanteSoloVeSusTickets debe fallar (la usuaria vería los 3 tickets). Revierta el cambio.
 */
class TicketViewModelTest {
    private lateinit var vm: TicketViewModel

    @Before fun preparar() {
        repoLimpio()
        vm = TicketViewModel()
    }

    /* Comprueba que un login correcto devuelva true y deje al usuario con sesión iniciada. */
    @Test fun loginCorrectoDevuelveVerdaderoYGuardaElUsuario() {
        assertTrue(vm.login("admin", "1234"))
        assertNotNull(vm.usuario.value)
    }

    /* Comprueba que un login incorrecto devuelva false y no deje ninguna sesión iniciada. */
    @Test fun loginIncorrectoDevuelveFalsoYNoGuardaUsuario() {
        assertFalse(vm.login("admin", "mala"))
        assertNull(vm.usuario.value)
    }

    /* Comprueba que cerrar sesión deje al ViewModel sin usuario. */
    @Test fun logoutBorraElUsuarioActual() {
        vm.login("ana", "1234")
        vm.logout()
        assertNull(vm.usuario.value)
    }

    /* Comprueba que el administrador vea los 3 tickets. */
    @Test fun visiblesAdministradorVeTodosLosTickets() {
        vm.login("admin", "1234")
        assertEquals(3, vm.visibles(vm.tickets.value).size)
    }

    /* Comprueba que un solicitante (Ana) vea solo los tickets que ella creó (el 1 y el 3). */
    @Test fun visiblesSolicitanteSoloVeSusTickets() {
        vm.login("ana", "1234")
        assertEquals(listOf(1, 3), vm.visibles(vm.tickets.value).map { it.id })
    }

    /* Comprueba que un responsable (Pedro) vea solo los tickets asignados a él (el 2 y el 3). */
    @Test fun visiblesResponsableSoloVeLosAsignados() {
        vm.login("pedro", "1234")
        assertEquals(listOf(2, 3), vm.visibles(vm.tickets.value).map { it.id })
    }

    /* Comprueba que, sin sesión iniciada, no se muestre ningún ticket. */
    @Test fun visiblesSinSesionDevuelveListaVacia() {
        assertTrue(vm.visibles(vm.tickets.value).isEmpty())
    }

    /* Comprueba que crear un ticket devuelva el código del ticket nuevo (MPAZ-0004). */
    @Test fun crearDevuelveElCodigoDelNuevoTicket() {
        vm.login("ana", "1234")
        assertEquals("MPAZ-0004", vm.crear("Titulo", "Desc", Categoria.OTRA, "Otra", "Patio", emptyList()))
    }

    /* Comprueba que priorizar desde el ViewModel cambie la prioridad del ticket. */
    @Test fun priorizarActualizaLaPrioridadDelTicket() {
        vm.login("admin", "1234")
        vm.priorizar(1, Categoria.TECNOLOGIA, Prioridad.ALTA)
        assertEquals(Prioridad.ALTA, ticketDe(1).prioridad)
    }

    /* Comprueba que asignar desde el ViewModel deje al responsable elegido en el ticket. */
    @Test fun asignarDejaAlResponsableEnElTicket() {
        vm.login("admin", "1234")
        vm.asignar(1, usuarioDe(5))
        assertEquals(5, ticketDe(1).asignadoA)
    }

    /* Comprueba que cambiar el estado desde el ViewModel actualice el ticket. */
    @Test fun cambiarEstadoActualizaElEstadoDelTicket() {
        vm.login("pedro", "1234")
        vm.cambiarEstado(3, Estado.SOLUCIONADO)
        assertEquals(Estado.SOLUCIONADO, ticketDe(3).estado)
    }

    /* Comprueba que el comentario se guarde con el texto escrito por el usuario que tiene la sesión iniciada. */
    @Test fun comentarAgregaUnComentarioDelUsuarioActual() {
        vm.login("ana", "1234")
        vm.comentar(1, "Hola")
        assertEquals("Hola", ticketDe(1).comentarios.single().texto)
    }

    /* Comprueba que registrar un avance guarde las acciones realizadas en el ticket. */
    @Test fun registrarAvanceGuardaLasAcciones() {
        vm.login("pedro", "1234")
        vm.registrarAvance(2, "Reparé las patas", "")
        assertEquals("Reparé las patas", ticketDe(2).acciones)
    }

    /* Comprueba que la ruta de la foto de evidencia quede guardada en el ticket. */
    @Test fun agregarEvidenciaGuardaLaRutaDeLaFoto() {
        vm.login("pedro", "1234")
        vm.agregarEvidencia(2, "/foto.jpg")
        assertEquals(listOf("/foto.jpg"), ticketDe(2).evidencia)
    }
}
