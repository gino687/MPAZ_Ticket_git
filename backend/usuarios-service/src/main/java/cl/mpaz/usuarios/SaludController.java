package cl.mpaz.usuarios;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/** Ruta publica para que Render compruebe que el servicio esta vivo. */
@RestController
public class SaludController {
    @GetMapping("/salud")
    public Map<String, String> salud() { return Map.of("servicio", "usuarios", "estado", "ok"); }
}
