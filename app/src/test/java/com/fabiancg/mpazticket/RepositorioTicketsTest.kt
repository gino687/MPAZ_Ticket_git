package com.fabiancg.mpazticket

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/**
 * Pruebas de RepositorioTickets (sin emulador, con FakeTicketDao). Cada @Before parte con los datos de ejemplo:
 * usuarios 1 ana, 2 luis, 3 admin, 4 pedro, 5 tecnico; tickets 1 (pendiente), 2 (asignado a pedro), 3 (en proceso).
 * CÓMO VERIFICAR: en RepositorioTickets.crear cambie "MPAZ-%04d" por "MPAZ-%03d":
 * crearGeneraCodigoConFormatoMpaz debe fallar. Revierta el cambio.
 */
class RepositorioTicketsTest {
    @Before fun preparar() { repoLimpio() }

    // ---------- iniciar / iniciarCon
    /* Comprueba que la primera vez que se abre la app (base vacía) se creen los 5 usuarios y los 3 tickets de ejemplo. */
    @Test fun iniciarEnBaseVaciaCargaUsuariosYTicketsDeEjemplo() {
        assertEquals(5, RepositorioTickets.usuarios.size)
        assertEquals(3, RepositorioTickets.tickets.value.size)
    }

    /* Comprueba que, si la base ya tiene datos, se carguen esos datos y no los de ejemplo. */
    @Test fun iniciarConBaseExistenteCargaLosDatosGuardados() {
        RepositorioTickets.reiniciarParaPruebas()
        val fake = FakeTicketDao().also { it.precargar() }
        RepositorioTickets.iniciarCon(fake)
        assertEquals(1, RepositorioTickets.usuarios.size)
        assertEquals("MPAZ-0007", RepositorioTickets.tickets.value.single().codigo)
    }

    /* Comprueba que el siguiente ticket continúe la numeración (MPAZ-0008 si el último era el 7), sin repetir códigos. */
    @Test fun iniciarContinuaElContadorDesdeElMayorId() {
        RepositorioTickets.reiniciarParaPruebas()
        RepositorioTickets.iniciarCon(FakeTicketDao().also { it.precargar() })
        val nuevo = RepositorioTickets.crear(usuarioDe(1), "Titulo", "Desc", Categoria.OTRA, "Otra", "Patio", emptyList())
        assertEquals("MPAZ-0008", nuevo.codigo)
    }

    /* Comprueba que reiniciarParaPruebas deje sin usuarios ni tickets, para que cada prueba parta desde cero. */
    @Test fun reiniciarParaPruebasDejaTodoVacio() {
        RepositorioTickets.reiniciarParaPruebas()
        assertTrue(RepositorioTickets.tickets.value.isEmpty())
        assertTrue(RepositorioTickets.usuarios.isEmpty())
    }

    // ---------- usuario / autenticar
    /* Comprueba que se encuentre un usuario a partir de su id. */
    @Test fun usuarioEncuentraPorId() {
        assertEquals("Ana Rojas", RepositorioTickets.usuario(1)?.nombre)
    }

    /* Comprueba que un id nulo (ticket sin responsable) devuelva null en vez de fallar. */
    @Test fun usuarioConIdNuloDevuelveNulo() {
        assertNull(RepositorioTickets.usuario(null))
    }

    /* Comprueba que el login con usuario y clave correctos devuelva al usuario con su rol. */
    @Test fun autenticarConDatosCorrectosDevuelveElUsuario() {
        assertEquals(Rol.ADMINISTRADOR, RepositorioTickets.autenticar("admin", "1234")?.rol)
    }

    /* Comprueba que el login funcione aunque el usuario se escriba con mayúsculas o espacios sobrantes. */
    @Test fun autenticarIgnoraMayusculasYEspaciosDelUsuario() {
        assertNotNull(RepositorioTickets.autenticar("  ANA ", "1234"))
    }

    /* Comprueba que una clave incorrecta no permita entrar (devuelve null). */
    @Test fun autenticarConClaveIncorrectaDevuelveNulo() {
        assertNull(RepositorioTickets.autenticar("ana", "0000"))
    }

    // ---------- crear
    /* Comprueba que el primer ticket nuevo reciba el código MPAZ-0004 (con ceros a la izquierda). */
    @Test fun crearGeneraCodigoConFormatoMpaz() {
        val t = RepositorioTickets.crear(usuarioDe(1), "Titulo", "Desc", Categoria.OTRA, "Otra", "Patio", emptyList())
        assertEquals("MPAZ-0004", t.codigo)
    }

    /* Comprueba que un ticket nuevo quede Pendiente, con un evento "Ticket creado" y agregado a la lista. */
    @Test fun crearDejaElTicketPendienteConHistorialInicial() {
        val t = RepositorioTickets.crear(usuarioDe(1), "Titulo", "Desc", Categoria.OTRA, "Otra", "Patio", emptyList())
        assertEquals(Estado.PENDIENTE, t.estado)
        assertEquals("Ticket creado", t.historial.single().titulo)
        assertEquals(4, RepositorioTickets.tickets.value.size)
    }

    /* Comprueba que el ticket nuevo también se guarde en la base de datos (espera hasta 3 segundos porque se guarda en segundo plano). */
    @Test fun crearGuardaElTicketEnLaBaseDeDatos() {
        val fake = repoLimpio()
        val t = RepositorioTickets.crear(usuarioDe(1), "Titulo", "Desc", Categoria.OTRA, "Otra", "Patio", emptyList())
        assertTrue(esperarHasta { fake.ticketsGuardados.any { it.id == t.id } })
    }

    // ---------- priorizar
    /* Comprueba que el administrador pueda definir la prioridad y que el ticket pase de Pendiente a Revisado. */
    @Test fun priorizarDefinePrioridadYPasaDePendienteARevisado() {
        RepositorioTickets.priorizar(1, usuarioDe(3), Categoria.TECNOLOGIA, Prioridad.URGENTE)
        assertEquals(Prioridad.URGENTE, ticketDe(1).prioridad)
        assertEquals(Estado.REVISADO, ticketDe(1).estado)
    }

    /* Comprueba que, al cambiar la categoría, la subcategoría se ajuste a la primera de la nueva categoría. */
    @Test fun priorizarConOtraCategoriaUsaSuPrimeraSubcategoria() {
        RepositorioTickets.priorizar(1, usuarioDe(3), Categoria.MOBILIARIO, Prioridad.BAJA)
        assertEquals("Sillas", ticketDe(1).subcategoria)
    }

    // ---------- asignar
    /* Comprueba que al asignar un ticket quede el responsable, el estado Asignado y la fecha de asignación. */
    @Test fun asignarPonceResponsableYEstadoAsignado() {
        RepositorioTickets.asignar(1, usuarioDe(3), usuarioDe(4))
        assertEquals(4, ticketDe(1).asignadoA)
        assertEquals(Estado.ASIGNADO, ticketDe(1).estado)
        assertNotNull(ticketDe(1).fechaAsignacion)
    }

    /* Comprueba que al reasignar un ticket el historial diga de qué responsable a cuál se cambió. */
    @Test fun reasignarRegistraElCambioEnElHistorial() {
        RepositorioTickets.asignar(2, usuarioDe(3), usuarioDe(5))
        assertTrue(ticketDe(2).historial.last().detalle.contains("Reasignado de Pedro Díaz a Marta Vega"))
    }

    // ---------- cambiarEstado
    /* Comprueba que al marcar un ticket como Solucionado se guarde la fecha de solución. */
    @Test fun cambiarEstadoASolucionadoRegistraFechaDeSolucion() {
        RepositorioTickets.cambiarEstado(3, usuarioDe(4), Estado.SOLUCIONADO)
        assertNotNull(ticketDe(3).fechaSolucion)
    }

    /* Comprueba que al cerrar un ticket se guarde la fecha de cierre. */
    @Test fun cambiarEstadoACerradoRegistraFechaDeCierre() {
        RepositorioTickets.cambiarEstado(3, usuarioDe(3), Estado.CERRADO)
        assertNotNull(ticketDe(3).fechaCierre)
    }

    /* Comprueba que el historial explique el cambio con el formato "De «X» a «Y»". */
    @Test fun cambiarEstadoExplicaDeQueEstadoAQueEstado() {
        RepositorioTickets.cambiarEstado(3, usuarioDe(4), Estado.SOLUCIONADO)
        assertTrue(ticketDe(3).historial.last().detalle.startsWith("De «En proceso» a «Solucionado»"))
    }

    // ---------- comentar
    /* Comprueba que un comentario nuevo se agregue al ticket con el nombre de quien lo escribió. */
    @Test fun comentarAgregaElComentarioConSuAutor() {
        RepositorioTickets.comentar(1, usuarioDe(1), "Hola")
        assertEquals("Ana Rojas", ticketDe(1).comentarios.single().autor)
    }

    /* Comprueba que comentar no ensucie el historial de cambios (solo se guarda el comentario). */
    @Test fun comentarNoAgregaEventosAlHistorial() {
        RepositorioTickets.comentar(1, usuarioDe(1), "Hola")
        assertEquals(1, ticketDe(1).historial.size)
    }

    // ---------- registrarAvance
    /* Comprueba que el responsable pueda guardar las acciones realizadas y los materiales que necesita. */
    @Test fun registrarAvanceGuardaAccionesYMateriales() {
        RepositorioTickets.registrarAvance(3, usuarioDe(4), "Cambié la llave", "Sellante")
        assertEquals("Cambié la llave", ticketDe(3).acciones)
        assertEquals("Sellante", ticketDe(3).materiales)
    }

    /* Comprueba que, si no se piden materiales, el historial diga "ninguna". */
    @Test fun registrarAvanceSinMaterialesLoIndicaEnElHistorial() {
        RepositorioTickets.registrarAvance(3, usuarioDe(4), "Cambié la llave", "")
        assertTrue(ticketDe(3).historial.last().detalle.contains("ninguna"))
    }

    // ---------- agregarEvidencia
    /* Comprueba que la foto de evidencia se agregue al ticket y quede registrada en el historial. */
    @Test fun agregarEvidenciaAnadeLaRutaDeLaFoto() {
        RepositorioTickets.agregarEvidencia(3, usuarioDe(4), "/ruta.jpg")
        assertEquals(listOf("/ruta.jpg"), ticketDe(3).evidencia)
        assertFalse(ticketDe(3).historial.isEmpty())
    }
}
