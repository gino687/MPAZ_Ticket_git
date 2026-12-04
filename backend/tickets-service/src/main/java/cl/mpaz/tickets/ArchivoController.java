package cl.mpaz.tickets;

import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.Map;
import java.util.concurrent.TimeUnit;

/**
 * Fotografias de los tickets.
 *   POST /api/archivos      cuerpo = bytes de la imagen (Content-Type: image/jpeg) -> {"ref": "archivo:<id>"}
 *   GET  /api/archivos/{id} devuelve la imagen
 * Cualquier usuario con sesion puede subir y ver fotos.
 */
@RestController
@RequestMapping("/api/archivos")
public class ArchivoController {
    private static final int MAX_BYTES = 8 * 1024 * 1024;
    private final ArchivoRepository repo;

    public ArchivoController(ArchivoRepository repo) { this.repo = repo; }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Map<String, String> subir(@RequestHeader(value = "Content-Type", defaultValue = "") String tipo,
                                     @RequestBody byte[] datos) {
        if (!tipo.startsWith("image/")) throw new ResponseStatusException(HttpStatus.UNSUPPORTED_MEDIA_TYPE, "Solo se aceptan imagenes");
        if (datos.length == 0) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "La imagen esta vacia");
        if (datos.length > MAX_BYTES) throw new ResponseStatusException(HttpStatus.PAYLOAD_TOO_LARGE, "La imagen supera los 8 MB");
        Archivo a = new Archivo();
        a.tipo = tipo; a.contenido = datos; a.creado = System.currentTimeMillis();
        repo.save(a);
        return Map.of("ref", "archivo:" + a.id);
    }

    @GetMapping("/{id}")
    public ResponseEntity<byte[]> obtener(@PathVariable long id) {
        Archivo a = repo.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Imagen no encontrada"));
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(a.tipo))
                .cacheControl(CacheControl.maxAge(7, TimeUnit.DAYS).cachePrivate())
                .body(a.contenido);
    }
}
