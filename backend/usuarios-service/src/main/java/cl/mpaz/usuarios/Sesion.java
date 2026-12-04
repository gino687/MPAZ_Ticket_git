package cl.mpaz.usuarios;

import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

/** Datos del usuario que hizo la peticion (salen del token JWT). */
public record Sesion(long id, String nombre, String cargo, Rol rol, String token) {
    public void exigir(Rol requerido) {
        if (rol != requerido) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Su rol no permite esta operacion");
        }
    }
}
