package cl.mpaz.usuarios;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.util.List;

/** Objetos que viajan por la API REST. Nunca incluyen la clave. */
public final class Dtos {
    private Dtos() {}

    public record UsuarioDto(Long id, String nombre, String cargo, Rol rol, String usuario) {
        public static UsuarioDto de(Usuario u) {
            return new UsuarioDto(u.id, u.nombre, u.cargo, u.rol, u.usuario);
        }
    }

    public record LoginSolicitud(@NotBlank String usuario, @NotBlank String clave) {}

    public record SesionDto(String token, UsuarioDto usuario) {}

    public record UsuarioSolicitud(@NotBlank String nombre, String cargo, @NotNull Rol rol,
                                   @NotBlank String usuario, String clave) {}

    /** Usuario tal como estaba en la base local (Room), con su id original. */
    public record UsuarioImportar(@NotNull Long id, @NotBlank String nombre, String cargo, @NotNull Rol rol,
                                  @NotBlank String usuario, String clave) {}

    public record ResultadoImportacion(int importados, int omitidos, List<String> detalle) {}
}
