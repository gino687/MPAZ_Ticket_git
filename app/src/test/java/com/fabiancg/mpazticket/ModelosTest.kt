package com.fabiancg.mpazticket

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Pruebas de Modelos.kt (enums, Ticket y Catalogo). Se ejecutan en src/test, sin emulador.
 * CÓMO VERIFICAR: cambie temporalmente en Modelos.kt la etiqueta EN_PROCESO("En proceso") por "En curso":
 * la prueba etiquetaDeEstadoEnProceso debe fallar. Revierta el cambio.
 */
class ModelosTest {
    /* Comprueba que el estado EN_PROCESO se muestre en pantalla con el texto "En proceso". */
    @Test fun etiquetaDeEstadoEnProceso() {
        assertEquals("En proceso", Estado.EN_PROCESO.etiqueta)
    }

    /* Comprueba que el rol ADMINISTRADOR se muestre como "Administrador (TI)". */
    @Test fun etiquetaDeRolAdministradorIncluyeTI() {
        assertEquals("Administrador (TI)", Rol.ADMINISTRADOR.etiqueta)
    }

    /* Comprueba que un ticket recién creado, sin indicar estado ni prioridad, parte como Pendiente, Sin definir y sin responsable. */
    @Test fun ticketNuevoPartePendienteYSinDefinir() {
        val t = Ticket(1, "MPAZ-0001", "T", "D", Categoria.OTRA, "Otra", "Patio", emptyList(), 1, 0L)
        assertEquals(Estado.PENDIENTE, t.estado)
        assertEquals(Prioridad.SIN_DEFINIR, t.prioridad)
        assertNull(t.asignadoA)
    }

    /* Comprueba que ninguna categoría quede sin subcategorías en el catálogo (si no, el selector del formulario quedaría vacío). */
    @Test fun catalogoTieneSubcategoriasParaCadaCategoria() {
        Categoria.entries.forEach { assertTrue(Catalogo.subcategorias.getValue(it).isNotEmpty()) }
    }

    /* Comprueba que la lista de ubicaciones incluya "Biblioteca". */
    @Test fun catalogoIncluyeLaBiblioteca() {
        assertTrue("Biblioteca" in Catalogo.ubicaciones)
    }
}
