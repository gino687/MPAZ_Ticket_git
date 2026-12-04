package cl.mpaz.tickets;

import cl.mpaz.tickets.Solicitudes.*;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.ArrayList;
import java.util.List;

/** Casos de uso de los tickets, con los permisos por rol que antes solo existian en la interfaz de la app. */
@Service
public class TicketService {
    private final TicketRepository repo;
    private final UsuariosClient usuarios;

    public TicketService(TicketRepository repo, UsuariosClient usuarios) {
        this.repo = repo; this.usuarios = usuarios;
    }

    private static long ahora() { return System.currentTimeMillis(); }

    private static ResponseStatusException error(HttpStatus estado, String mensaje) {
        return new ResponseStatusException(estado, mensaje);
    }

    /** Cada perfil ve solo lo que le corresponde. */
    private static boolean puedeVer(Sesion s, Ticket t) {
        return switch (s.rol()) {
            case ADMINISTRADOR -> true;
            case SOLICITANTE -> t.solicitanteId == s.id();
            case RESPONSABLE -> t.asignadoA != null && t.asignadoA == s.id();
        };
    }

    private Ticket cargar(Sesion s, long id) {
        Ticket t = repo.findById(id).orElseThrow(() -> error(HttpStatus.NOT_FOUND, "Ticket no encontrado"));
        if (!puedeVer(s, t)) throw error(HttpStatus.NOT_FOUND, "Ticket no encontrado");
        return t;
    }

    private static void exigirAbierto(Ticket t) {
        if (!t.estado.abierto()) throw error(HttpStatus.CONFLICT, "El ticket ya esta " + t.estado.etiqueta.toLowerCase());
    }

    private static void exigirResponsable(Sesion s, Ticket t) {
        if (s.rol() != Rol.RESPONSABLE || t.asignadoA == null || t.asignadoA != s.id()) {
            throw error(HttpStatus.FORBIDDEN, "Solo el responsable asignado puede hacer esto");
        }
    }

    // ------------------------------------------------------------------ leer
    @Transactional(readOnly = true)
    public List<TicketDto> listar(Sesion s) {
        List<Ticket> lista = switch (s.rol()) {
            case ADMINISTRADOR -> repo.findAllByOrderByIdAsc();
            case SOLICITANTE -> repo.findBySolicitanteIdOrderByIdAsc(s.id());
            case RESPONSABLE -> repo.findByAsignadoAOrderByIdAsc(s.id());
        };
        return lista.stream().map(TicketDto::de).toList();
    }

    @Transactional(readOnly = true)
    public TicketDto obtener(Sesion s, long id) { return TicketDto.de(cargar(s, id)); }

    // ------------------------------------------------------------------ crear
    @Transactional
    public TicketDto crear(Sesion s, Crear r) {
        if (s.rol() == Rol.RESPONSABLE) throw error(HttpStatus.FORBIDDEN, "Su rol no puede crear tickets");
        Ticket t = Ticket.nuevo(repo.siguienteId(), s, r.titulo().trim(), r.descripcion().trim(), r.categoria(),
                r.subcategoria(), r.ubicacion(), r.fotos(), ahora());
        return TicketDto.de(repo.save(t));
    }

    // ------------------------------------------------------------------ administrador
    @Transactional
    public TicketDto priorizar(Sesion s, long id, Prioridades r) {
        s.exigir(Rol.ADMINISTRADOR);
        if (r.prioridad() == Prioridad.SIN_DEFINIR) throw error(HttpStatus.BAD_REQUEST, "Debe elegir una prioridad");
        Ticket t = cargar(s, id);
        exigirAbierto(t);
        t.priorizar(s, r.categoria(), r.prioridad(), ahora());
        return TicketDto.de(t);
    }

    @Transactional
    public TicketDto asignar(Sesion s, long id, Asignacion r) {
        s.exigir(Rol.ADMINISTRADOR);
        Ticket t = cargar(s, id);
        exigirAbierto(t);
        UsuariosClient.UsuarioRemoto resp = usuarios.obtener(r.responsableId(), s.token())
                .orElseThrow(() -> error(HttpStatus.BAD_REQUEST, "El responsable no existe"));
        if (resp.rol() != Rol.RESPONSABLE) throw error(HttpStatus.BAD_REQUEST, "El usuario elegido no es un responsable");
        String anterior = null;
        if (t.asignadoA != null) {
            anterior = usuarios.obtener(t.asignadoA, s.token()).map(UsuariosClient.UsuarioRemoto::nombre)
                    .orElse("usuario " + t.asignadoA);
        }
        t.asignar(s, resp.id(), resp.nombre(), resp.cargo(), anterior, ahora());
        return TicketDto.de(t);
    }

    // ------------------------------------------------------------------ estado (segun el rol)
    @Transactional
    public TicketDto cambiarEstado(Sesion s, long id, CambioEstado r) {
        Ticket t = cargar(s, id);
        exigirAbierto(t);
        Estado actual = t.estado, nuevo = r.estado();
        boolean permitido = switch (s.rol()) {
            case ADMINISTRADOR -> true;
            case RESPONSABLE -> t.asignadoA != null && t.asignadoA == s.id()
                    && ((actual == Estado.ASIGNADO && nuevo == Estado.EN_PROCESO)
                    || (actual == Estado.EN_PROCESO && nuevo == Estado.SOLUCIONADO));
            case SOLICITANTE -> t.solicitanteId == s.id() && actual == Estado.PENDIENTE && nuevo == Estado.CANCELADO;
        };
        if (!permitido) throw error(HttpStatus.FORBIDDEN, "Ese cambio de estado no esta permitido para su rol");
        if (s.rol() == Rol.RESPONSABLE && nuevo == Estado.SOLUCIONADO && t.acciones.isBlank()) {
            throw error(HttpStatus.BAD_REQUEST, "Describa las acciones realizadas antes de marcarlo como solucionado");
        }
        t.cambiarEstado(s, nuevo, ahora());
        return TicketDto.de(t);
    }

    // ------------------------------------------------------------------ comentarios, avances y evidencia
    @Transactional
    public TicketDto comentar(Sesion s, long id, NuevoComentario r) {
        Ticket t = cargar(s, id);
        exigirAbierto(t);
        t.comentar(s, r.texto().trim(), ahora());
        return TicketDto.de(t);
    }

    @Transactional
    public TicketDto registrarAvance(Sesion s, long id, Avance r) {
        Ticket t = cargar(s, id);
        exigirResponsable(s, t);
        exigirAbierto(t);
        t.registrarAvance(s, r.acciones() == null ? "" : r.acciones().trim(), r.materiales() == null ? "" : r.materiales().trim(), ahora());
        return TicketDto.de(t);
    }

    @Transactional
    public TicketDto agregarEvidencia(Sesion s, long id, Evidencia r) {
        Ticket t = cargar(s, id);
        exigirResponsable(s, t);
        exigirAbierto(t);
        t.agregarEvidencia(s, r.ref(), ahora());
        return TicketDto.de(t);
    }

    // ------------------------------------------------------------------ eliminar e importar
    @Transactional
    public void eliminar(Sesion s, long id) {
        s.exigir(Rol.ADMINISTRADOR);
        repo.delete(cargar(s, id));
    }

    /**
     * Importa tickets de la base local (Room) conservando id, codigo, fechas, comentarios e historial.
     * No sobrescribe nada: si el id o el codigo ya existen, el ticket se omite.
     */
    @Transactional
    public ResultadoImportacion importar(Sesion s, List<TicketDto> lista) {
        s.exigir(Rol.ADMINISTRADOR);
        int importados = 0, omitidos = 0;
        List<String> detalle = new ArrayList<>();
        for (TicketDto d : lista) {
            if (d.id() == null || d.codigo() == null || d.titulo() == null || d.categoria() == null
                    || d.solicitanteId() == null || d.creado() == null) {
                omitidos++;
                detalle.add("Omitido (datos incompletos): id " + d.id());
                continue;
            }
            boolean existe = repo.existsById(d.id()) || repo.existsByCodigo(d.codigo());
            if (existe) {
                omitidos++;
                detalle.add("Omitido (ya existe): " + d.codigo());
                continue;
            }
            repo.save(Ticket.desde(d));
            importados++;
        }
        repo.ajustarSecuencia();
        return new ResultadoImportacion(importados, omitidos, detalle);
    }
}
