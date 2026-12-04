package cl.mpaz.tickets;

import cl.mpaz.tickets.Solicitudes.*;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * API REST de tickets (todas exigen Authorization: Bearer <token>).
 *   GET    /api/tickets                 lista los tickets que el usuario puede ver
 *   GET    /api/tickets/{id}            un ticket
 *   POST   /api/tickets                 crear
 *   PATCH  /api/tickets/{id}/prioridad  categoria y prioridad (ADMINISTRADOR)
 *   PATCH  /api/tickets/{id}/asignacion asignar o reasignar responsable (ADMINISTRADOR)
 *   PATCH  /api/tickets/{id}/estado     cambiar estado (segun rol)
 *   POST   /api/tickets/{id}/comentarios
 *   PUT    /api/tickets/{id}/avance     acciones y materiales (RESPONSABLE asignado)
 *   POST   /api/tickets/{id}/evidencias (RESPONSABLE asignado)
 *   DELETE /api/tickets/{id}            eliminar (ADMINISTRADOR)
 *   POST   /api/tickets/importar        migrar tickets locales (ADMINISTRADOR)
 */
@RestController
@RequestMapping("/api/tickets")
public class TicketController {
    private final TicketService servicio;

    public TicketController(TicketService servicio) { this.servicio = servicio; }

    @GetMapping
    public List<TicketDto> listar(@RequestAttribute("sesion") Sesion s) { return servicio.listar(s); }

    @GetMapping("/{id}")
    public TicketDto obtener(@RequestAttribute("sesion") Sesion s, @PathVariable long id) { return servicio.obtener(s, id); }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public TicketDto crear(@RequestAttribute("sesion") Sesion s, @Valid @RequestBody Crear r) { return servicio.crear(s, r); }

    @PatchMapping("/{id}/prioridad")
    public TicketDto priorizar(@RequestAttribute("sesion") Sesion s, @PathVariable long id, @Valid @RequestBody Prioridades r) {
        return servicio.priorizar(s, id, r);
    }

    @PatchMapping("/{id}/asignacion")
    public TicketDto asignar(@RequestAttribute("sesion") Sesion s, @PathVariable long id, @Valid @RequestBody Asignacion r) {
        return servicio.asignar(s, id, r);
    }

    @PatchMapping("/{id}/estado")
    public TicketDto cambiarEstado(@RequestAttribute("sesion") Sesion s, @PathVariable long id, @Valid @RequestBody CambioEstado r) {
        return servicio.cambiarEstado(s, id, r);
    }

    @PostMapping("/{id}/comentarios")
    @ResponseStatus(HttpStatus.CREATED)
    public TicketDto comentar(@RequestAttribute("sesion") Sesion s, @PathVariable long id, @Valid @RequestBody NuevoComentario r) {
        return servicio.comentar(s, id, r);
    }

    @PutMapping("/{id}/avance")
    public TicketDto avance(@RequestAttribute("sesion") Sesion s, @PathVariable long id, @Valid @RequestBody Avance r) {
        return servicio.registrarAvance(s, id, r);
    }

    @PostMapping("/{id}/evidencias")
    @ResponseStatus(HttpStatus.CREATED)
    public TicketDto evidencia(@RequestAttribute("sesion") Sesion s, @PathVariable long id, @Valid @RequestBody Evidencia r) {
        return servicio.agregarEvidencia(s, id, r);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void eliminar(@RequestAttribute("sesion") Sesion s, @PathVariable long id) { servicio.eliminar(s, id); }

    @PostMapping("/importar")
    public ResultadoImportacion importar(@RequestAttribute("sesion") Sesion s, @RequestBody List<TicketDto> lista) {
        return servicio.importar(s, lista);
    }
}
