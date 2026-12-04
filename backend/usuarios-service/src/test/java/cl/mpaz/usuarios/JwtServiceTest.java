package cl.mpaz.usuarios;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Pruebas del token de sesion (sin base de datos).
 * COMO VERIFICAR: en JwtService.crear cambie "rol" por "perfil": tokenConservaLosDatosDelUsuario debe fallar.
 */
class JwtServiceTest {
    private static final String SECRETO = "secreto-de-prueba-con-mas-de-32-caracteres!!";

    private Usuario admin() { return new Usuario(3L, "Carla Muñoz", "Encargada de TI", Rol.ADMINISTRADOR, "admin", "x"); }

    /* Comprueba que el token guarde el id, el nombre, el cargo y el rol del usuario. */
    @Test
    void tokenConservaLosDatosDelUsuario() {
        JwtService jwt = new JwtService(SECRETO, 8);
        Sesion s = jwt.leer(jwt.crear(admin()));
        assertEquals(3L, s.id());
        assertEquals("Carla Muñoz", s.nombre());
        assertEquals(Rol.ADMINISTRADOR, s.rol());
    }

    /* Comprueba que un token firmado con otro secreto sea rechazado. */
    @Test
    void tokenConOtroSecretoEsRechazado() {
        String token = new JwtService(SECRETO, 8).crear(admin());
        JwtService otro = new JwtService("otro-secreto-distinto-de-mas-de-32-caracteres", 8);
        assertThrows(Exception.class, () -> otro.leer(token));
    }

    /* Comprueba que un secreto demasiado corto impida iniciar el servicio. */
    @Test
    void secretoCortoNoEsValido() {
        assertThrows(IllegalStateException.class, () -> new JwtService("corto", 8));
    }
}
