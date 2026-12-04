package cl.mpaz.tickets;

import java.util.List;

/** Ticket tal como viaja por la API. Los nombres de los campos son los mismos del modelo Ticket de la app Android. */
public record TicketDto(
        Long id, String codigo, String titulo, String descripcion,
        Categoria categoria, String subcategoria, String ubicacion, List<String> fotos,
        Long solicitanteId, Long creado, Prioridad prioridad, Estado estado,
        Long asignadoA, Long fechaAsignacion, List<ComentarioDto> comentarios,
        String acciones, String materiales, List<String> evidencia,
        Long fechaSolucion, Long fechaCierre, List<EventoDto> historial) {

    public record ComentarioDto(String autor, Rol rol, String texto, Long fecha) {}

    public record EventoDto(Long fecha, String titulo, String detalle, String autor) {}

    public static TicketDto de(Ticket t) {
        return new TicketDto(t.id, t.codigo, t.titulo, t.descripcion, t.categoria, t.subcategoria, t.ubicacion,
                List.copyOf(t.fotos), t.solicitanteId, t.creado, t.prioridad, t.estado, t.asignadoA, t.fechaAsignacion,
                t.comentarios.stream().map(c -> new ComentarioDto(c.autor, c.rol, c.texto, c.fecha)).toList(),
                t.acciones, t.materiales, List.copyOf(t.evidencia), t.fechaSolucion, t.fechaCierre,
                t.historial.stream().map(e -> new EventoDto(e.fecha, e.titulo, e.detalle, e.autor)).toList());
    }
}
