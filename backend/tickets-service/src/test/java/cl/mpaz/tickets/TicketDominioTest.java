package cl.mpaz.tickets;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Pruebas de las reglas del ticket (sin base de datos ni servidor). Son las mismas reglas que antes se probaban
 * en RepositorioTicketsTest de la app. Se ejecutan con: mvn test
 * COMO VERIFICAR: en Ticket.nuevo cambie "MPAZ-%04d" por "MPAZ-%03d": codigoTieneFormatoMpaz debe fallar.
 */
class TicketDominioTest {
    private final Sesion ana = new Sesion(1, "Ana Rojas", "Profesora", Rol.SOLICITANTE, "t");
    private final Sesion admin = new Sesion(3, "Carla Muñoz", "Encargada de TI", Rol.ADMINISTRADOR, "t");
    private final Sesion pedro = new Sesion(4, "Pedro Díaz", "Auxiliar de mantención", Rol.RESPONSABLE, "t");
    private Ticket t;

    @BeforeEach
    void preparar() {
        t = Ticket.nuevo(4, ana, "Proyector roto", "No enciende desde el lunes", Categoria.TECNOLOGIA,
                "Proyector", "Sala de clases", List.of(), 1000L);
    }

    /* Comprueba que el codigo visible tenga el formato MPAZ-0004 (con ceros a la izquierda). */
    @Test
    void codigoTieneFormatoMpaz() { assertEquals("MPAZ-0004", t.codigo); }

    /* Comprueba que un ticket nuevo quede Pendiente, Sin definir y con el evento "Ticket creado". */
    @Test
    void ticketNuevoQuedaPendienteConHistorialInicial() {
        assertEquals(Estado.PENDIENTE, t.estado);
        assertEquals(Prioridad.SIN_DEFINIR, t.prioridad);
        assertEquals("Ticket creado", t.historial.get(0).titulo);
    }

    /* Comprueba que priorizar defina la prioridad y pase el ticket de Pendiente a Revisado. */
    @Test
    void priorizarPasaDePendienteARevisado() {
        t.priorizar(admin, Categoria.TECNOLOGIA, Prioridad.URGENTE, 2000L);
        assertEquals(Prioridad.URGENTE, t.prioridad);
        assertEquals(Estado.REVISADO, t.estado);
    }

    /* Comprueba que al cambiar la categoria la subcategoria pase a la primera de la nueva categoria. */
    @Test
    void priorizarConOtraCategoriaUsaSuPrimeraSubcategoria() {
        t.priorizar(admin, Categoria.MOBILIARIO, Prioridad.BAJA, 2000L);
        assertEquals("Sillas", t.subcategoria);
    }

    /* Comprueba que asignar deje al responsable, el estado Asignado y la fecha de asignacion. */
    @Test
    void asignarDejaResponsableYEstadoAsignado() {
        t.asignar(admin, 4, "Pedro Díaz", "Auxiliar de mantención", null, 3000L);
        assertEquals(4L, t.asignadoA);
        assertEquals(Estado.ASIGNADO, t.estado);
        assertEquals(3000L, t.fechaAsignacion);
    }

    /* Comprueba que reasignar explique de que responsable a cual se cambio. */
    @Test
    void reasignarIndicaElCambioEnElHistorial() {
        t.asignar(admin, 4, "Pedro Díaz", "Auxiliar de mantención", null, 3000L);
        t.asignar(admin, 5, "Marta Vega", "Técnico de TI", "Pedro Díaz", 4000L);
        assertTrue(t.historial.get(t.historial.size() - 1).detalle.contains("Reasignado de Pedro Díaz a Marta Vega"));
    }

    /* Comprueba que marcar Solucionado guarde la fecha de solucion y explique el cambio. */
    @Test
    void solucionadoRegistraFechaYDetalle() {
        t.estado = Estado.EN_PROCESO;
        t.cambiarEstado(pedro, Estado.SOLUCIONADO, 5000L);
        assertEquals(5000L, t.fechaSolucion);
        assertTrue(t.historial.get(t.historial.size() - 1).detalle.startsWith("De «En proceso» a «Solucionado»"));
    }

    /* Comprueba que cerrar un ticket guarde la fecha de cierre. */
    @Test
    void cerrarRegistraFechaDeCierre() {
        t.cambiarEstado(admin, Estado.CERRADO, 6000L);
        assertEquals(6000L, t.fechaCierre);
    }

    /* Comprueba que comentar agregue el comentario con su autor pero no ensucie el historial. */
    @Test
    void comentarNoAgregaEventosAlHistorial() {
        t.comentar(ana, "Hola", 2000L);
        assertEquals("Ana Rojas", t.comentarios.get(0).autor);
        assertEquals(1, t.historial.size());
    }

    /* Comprueba que, si no se piden materiales, el historial diga "ninguna". */
    @Test
    void avanceSinMaterialesDiceNinguna() {
        t.registrarAvance(pedro, "Cambie la llave", "", 2000L);
        assertTrue(t.historial.get(t.historial.size() - 1).detalle.contains("ninguna"));
    }

    /* Comprueba que cada evidencia se agregue a la lista y se cuente en el historial. */
    @Test
    void evidenciaSeAgregaYSeCuenta() {
        t.agregarEvidencia(pedro, "archivo:10", 2000L);
        t.agregarEvidencia(pedro, "archivo:11", 3000L);
        assertEquals(List.of("archivo:10", "archivo:11"), t.evidencia);
        assertTrue(t.historial.get(t.historial.size() - 1).detalle.contains("total de evidencias: 2"));
    }

    /* Comprueba que la lista de fotos se guarde como un texto con una referencia por linea y se lea igual. */
    @Test
    void conversorDeListasEsReversible() {
        ListaTextoConverter c = new ListaTextoConverter();
        List<String> fotos = List.of("archivo:1", "archivo:2");
        assertEquals("archivo:1\narchivo:2", c.convertToDatabaseColumn(fotos));
        assertEquals(fotos, c.convertToEntityAttribute("archivo:1\narchivo:2"));
        assertTrue(c.convertToEntityAttribute("").isEmpty());
    }

    /* Comprueba que un ticket importado conserve id, codigo, fechas, comentarios e historial originales. */
    @Test
    void ticketImportadoConservaSusDatos() {
        t.comentar(ana, "Hola", 2000L);
        Ticket copia = Ticket.desde(TicketDto.de(t));
        assertEquals(4L, copia.id);
        assertEquals("MPAZ-0004", copia.codigo);
        assertEquals(1000L, copia.creado);
        assertEquals(1, copia.comentarios.size());
        assertEquals(1, copia.historial.size());
    }
}
