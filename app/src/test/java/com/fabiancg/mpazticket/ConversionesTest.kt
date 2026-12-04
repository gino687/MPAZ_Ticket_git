package com.fabiancg.mpazticket

import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Pruebas de BaseDatos.kt: conversiones modelo <-> tabla y TicketDao.guardarCompleto (con FakeTicketDao).
 * CÓMO VERIFICAR: en BaseDatos.kt cambie SEPARADOR = "\n" por ";": ticketAEntidadUneFotosConSaltosDeLinea
 * debe fallar. Revierta el cambio.
 */
class ConversionesTest {
    /* Comprueba que al guardar un usuario en la base el rol se escriba como texto ("SOLICITANTE") y se conserve el nombre de usuario. */
    @Test fun usuarioAEntidadGuardaElNombreDelRol() {
        val e = usuarioEjemplo().aEntidad()
        assertEquals("SOLICITANTE", e.rol)
        assertEquals("ana", e.usuario)
    }

    /* Comprueba que un usuario guardado y leído de nuevo quede idéntico al original. */
    @Test fun entidadDeUsuarioVuelveAModelo() {
        val u = usuarioEjemplo()
        assertEquals(u, u.aEntidad().aModelo())
    }

    /* Comprueba que la lista de fotos se guarde como un solo texto, con una ruta por línea. */
    @Test fun ticketAEntidadUneFotosConSaltosDeLinea() {
        assertEquals("/a.jpg\n/b.jpg", ticketEjemplo().aEntidad().fotos)
    }

    /* Comprueba que categoría, estado y prioridad se guarden como texto (por su nombre) en la base. */
    @Test fun ticketAEntidadGuardaEnumsComoTexto() {
        val e = ticketEjemplo().aEntidad()
        assertEquals("TECNOLOGIA", e.categoria)
        assertEquals("PENDIENTE", e.estado)
        assertEquals("SIN_DEFINIR", e.prioridad)
    }

    /* Comprueba que cada comentario se guarde ligado a su ticket y con el rol del autor como texto. */
    @Test fun comentariosEntidadAsignaTicketIdYRol() {
        val c = ticketEjemplo().comentariosEntidad().single()
        assertEquals(7, c.ticketId)
        assertEquals("SOLICITANTE", c.rol)
        assertEquals("Hola", c.texto)
    }

    /* Comprueba que cada evento del historial se guarde ligado a su ticket, con su título y su fecha. */
    @Test fun eventosEntidadCopiaElHistorial() {
        val e = ticketEjemplo().eventosEntidad().single()
        assertEquals(7, e.ticketId)
        assertEquals("Ticket creado", e.titulo)
        assertEquals(1500L, e.fecha)
    }

    /* Comprueba que un ticket con sus comentarios e historial, guardado y leído de nuevo, quede idéntico al original. */
    @Test fun entidadDeTicketVuelveAModeloConComentariosYEventos() {
        val t = ticketEjemplo()
        assertEquals(t, t.aEntidad().aModelo(t.comentariosEntidad(), t.eventosEntidad()))
    }

    /* Comprueba que un ticket sin fotos se lea de la base con lista vacía (y no con un texto vacío como foto). */
    @Test fun entidadSinFotosVuelveConListaVacia() {
        val t = ticketEjemplo().copy(fotos = emptyList())
        val modelo = t.aEntidad().aModelo(emptyList(), emptyList())
        assertTrue(modelo.fotos.isEmpty())
    }

    /* Comprueba que guardarCompleto guarde el ticket, sus comentarios y su historial en una sola operación. */
    @Test fun guardarCompletoGuardaTicketComentariosYEventos() = runBlocking {
        val fake = FakeTicketDao()
        val t = ticketEjemplo()
        fake.guardarCompleto(t.aEntidad(), t.comentariosEntidad(), t.eventosEntidad())
        assertEquals(1, fake.ticketsGuardados.size)
        assertEquals(1, fake.comentariosGuardados.size)
        assertEquals(1, fake.eventosGuardados.size)
    }

    /* Comprueba que al guardar de nuevo un ticket se reemplacen sus comentarios anteriores y no se dupliquen. */
    @Test fun guardarCompletoReemplazaLosComentariosAnteriores() = runBlocking {
        val fake = FakeTicketDao()
        val t = ticketEjemplo()
        fake.guardarCompleto(t.aEntidad(), t.comentariosEntidad(), t.eventosEntidad())
        val sinComentarios = t.copy(comentarios = emptyList())
        fake.guardarCompleto(sinComentarios.aEntidad(), sinComentarios.comentariosEntidad(), sinComentarios.eventosEntidad())
        assertEquals(0, fake.comentariosGuardados.size)
        assertEquals(1, fake.eventosGuardados.size)
    }
}
