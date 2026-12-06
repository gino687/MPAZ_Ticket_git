package cl.mpaz.tickets;

import jakarta.persistence.*;

import java.util.ArrayList;
import java.util.List;

/**
 * Ticket con sus reglas de negocio (antes estaban en RepositorioTickets.kt de la app).
 * Cada operacion cambia el ticket y agrega la linea correspondiente al historial, con los mismos textos de siempre.
 */
@Entity
@Table(name = "tickets", schema = "tickets")
public class Ticket {
    @Id
    public Long id;
    public String codigo;
    public String titulo;
    public String descripcion;
    @Enumerated(EnumType.STRING)
    public Categoria categoria;
    public String subcategoria;
    public String ubicacion;
    @Basic
    @Convert(converter = ListaTextoConverter.class)
    public List<String> fotos = new ArrayList<>();
    public Long solicitanteId;
    public Long creado;
    @Enumerated(EnumType.STRING)
    public Prioridad prioridad = Prioridad.SIN_DEFINIR;
    @Enumerated(EnumType.STRING)
    public Estado estado = Estado.PENDIENTE;
    // Nombre de columna explicito: la regla automatica de Spring convierte "asignadoA" en "asignadoa" (sin guion bajo).
    @Column(name = "asignado_a")
    public Long asignadoA;
    public Long fechaAsignacion;
    public String acciones = "";
    public String materiales = "";
    @Basic
    @Convert(converter = ListaTextoConverter.class)
    public List<String> evidencia = new ArrayList<>();
    public Long fechaSolucion;
    public Long fechaCierre;

    @OneToMany(mappedBy = "ticket", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("fecha ASC, id ASC")
    public List<Comentario> comentarios = new ArrayList<>();

    @OneToMany(mappedBy = "ticket", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("fecha ASC, id ASC")
    public List<Evento> historial = new ArrayList<>();

    // ------------------------------------------------------------------ creacion
    public static Ticket nuevo(long id, Sesion s, String titulo, String descripcion, Categoria cat,
                               String sub, String ubic, List<String> fotos, long ahora) {
        Ticket t = new Ticket();
        t.id = id;
        t.codigo = String.format("MPAZ-%04d", id);
        t.titulo = titulo; t.descripcion = descripcion;
        t.categoria = cat; t.subcategoria = sub; t.ubicacion = ubic;
        t.fotos = fotos == null ? new ArrayList<>() : new ArrayList<>(fotos);
        t.solicitanteId = s.id();
        t.creado = ahora;
        t.evento(ahora, "Ticket creado",
                "Categoría: " + cat.etiqueta + " · " + sub + "\nUbicación: " + ubic
                        + "\nFotografías adjuntas: " + t.fotos.size(), s.autor());
        return t;
    }

    // ------------------------------------------------------------------ operaciones
    public void priorizar(Sesion s, Categoria cat, Prioridad prio, long ahora) {
        StringBuilder d = new StringBuilder("Categoría: ").append(categoria.etiqueta).append(" → ").append(cat.etiqueta)
                .append("\nPrioridad: ").append(prioridad.etiqueta).append(" → ").append(prio.etiqueta);
        if (estado == Estado.PENDIENTE) d.append("\nEstado: Pendiente → Revisado");
        if (cat != categoria) subcategoria = cat.primeraSubcategoria;
        categoria = cat;
        prioridad = prio;
        if (estado == Estado.PENDIENTE) estado = Estado.REVISADO;
        evento(ahora, "Categoría y prioridad definidas", d.toString(), s.autor());
    }

    /** [anteriorNombre] es null si el ticket no tenia responsable. */
    public void asignar(Sesion s, long respId, String respNombre, String respCargo, String anteriorNombre, long ahora) {
        StringBuilder d = new StringBuilder();
        if (anteriorNombre == null) d.append("Responsable asignado: ").append(respNombre).append(" (").append(respCargo).append(")");
        else d.append("Reasignado de ").append(anteriorNombre).append(" a ").append(respNombre).append(" (").append(respCargo).append(")");
        if (estado == Estado.PENDIENTE || estado == Estado.REVISADO) {
            d.append("\nEstado: ").append(estado.etiqueta).append(" → Asignado");
        }
        asignadoA = respId;
        fechaAsignacion = ahora;
        if (estado == Estado.PENDIENTE || estado == Estado.REVISADO || estado == Estado.ASIGNADO) estado = Estado.ASIGNADO;
        evento(ahora, "Asignación de responsable", d.toString(), s.autor());
    }

    public void cambiarEstado(Sesion s, Estado nuevo, long ahora) {
        String extra = switch (nuevo) {
            case SOLUCIONADO -> "\nSe registró la fecha de solución.";
            case CERRADO -> "\nSe confirmó la solución y se registró la fecha de cierre.";
            case CANCELADO -> "\nEl ticket fue cancelado.";
            default -> "";
        };
        String detalle = "De «" + estado.etiqueta + "» a «" + nuevo.etiqueta + "»" + extra;
        estado = nuevo;
        if (nuevo == Estado.SOLUCIONADO) fechaSolucion = ahora;
        if (nuevo == Estado.CERRADO) fechaCierre = ahora;
        evento(ahora, "Cambio de estado", detalle, s.autor());
    }

    /** Un comentario no genera linea en el historial. */
    public void comentar(Sesion s, String texto, long ahora) {
        Comentario c = new Comentario();
        c.ticket = this; c.autor = s.nombre(); c.rol = s.rol(); c.texto = texto; c.fecha = ahora;
        comentarios.add(c);
    }

    public void registrarAvance(Sesion s, String nuevasAcciones, String nuevosMateriales, long ahora) {
        String detalle = "Acciones realizadas: " + (nuevasAcciones.isBlank() ? "(sin descripción)" : nuevasAcciones)
                + "\nMateriales o información requerida: " + (nuevosMateriales.isBlank() ? "ninguna" : nuevosMateriales);
        acciones = nuevasAcciones;
        materiales = nuevosMateriales;
        evento(ahora, "Acciones registradas", detalle, s.autor());
    }

    public void agregarEvidencia(Sesion s, String ref, long ahora) {
        List<String> nueva = new ArrayList<>(evidencia);
        nueva.add(ref);
        evidencia = nueva;   // se reemplaza la lista para que JPA detecte el cambio
        evento(ahora, "Evidencia adjuntada",
                "Se adjuntó una fotografía de la reparación (total de evidencias: " + nueva.size() + ").", s.autor());
    }

    // ------------------------------------------------------------------ auxiliares
    private void evento(long ahora, String titulo, String detalle, String autor) {
        Evento e = new Evento();
        e.ticket = this; e.fecha = ahora; e.titulo = titulo; e.detalle = detalle; e.autor = autor;
        historial.add(e);
    }

    /** Reconstruye un ticket completo (con comentarios e historial) a partir de la base local, al migrar. */
    public static Ticket desde(TicketDto d) {
        Ticket t = new Ticket();
        t.id = d.id(); t.codigo = d.codigo(); t.titulo = d.titulo(); t.descripcion = d.descripcion();
        t.categoria = d.categoria(); t.subcategoria = d.subcategoria(); t.ubicacion = d.ubicacion();
        t.fotos = d.fotos() == null ? new ArrayList<>() : new ArrayList<>(d.fotos());
        t.solicitanteId = d.solicitanteId(); t.creado = d.creado();
        t.prioridad = d.prioridad() == null ? Prioridad.SIN_DEFINIR : d.prioridad();
        t.estado = d.estado() == null ? Estado.PENDIENTE : d.estado();
        t.asignadoA = d.asignadoA(); t.fechaAsignacion = d.fechaAsignacion();
        t.acciones = d.acciones() == null ? "" : d.acciones();
        t.materiales = d.materiales() == null ? "" : d.materiales();
        t.evidencia = d.evidencia() == null ? new ArrayList<>() : new ArrayList<>(d.evidencia());
        t.fechaSolucion = d.fechaSolucion(); t.fechaCierre = d.fechaCierre();
        if (d.comentarios() != null) {
            for (TicketDto.ComentarioDto c : d.comentarios()) {
                Comentario n = new Comentario();
                n.ticket = t; n.autor = c.autor(); n.rol = c.rol(); n.texto = c.texto(); n.fecha = c.fecha();
                t.comentarios.add(n);
            }
        }
        if (d.historial() != null) {
            for (TicketDto.EventoDto e : d.historial()) {
                Evento n = new Evento();
                n.ticket = t; n.fecha = e.fecha(); n.titulo = e.titulo();
                n.detalle = e.detalle() == null ? "" : e.detalle(); n.autor = e.autor();
                t.historial.add(n);
            }
        }
        return t;
    }
}
