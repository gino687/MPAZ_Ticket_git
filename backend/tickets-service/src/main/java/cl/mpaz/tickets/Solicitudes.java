package cl.mpaz.tickets;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;

/** Cuerpos de las peticiones. Las validaciones repiten las del formulario de la app. */
public final class Solicitudes {
    private Solicitudes() {}

    public record Crear(@NotBlank @Size(min = 5, max = 200) String titulo,
                        @NotBlank @Size(min = 10) String descripcion,
                        @NotNull Categoria categoria,
                        @NotBlank String subcategoria,
                        @NotBlank String ubicacion,
                        List<String> fotos) {}

    public record Prioridades(@NotNull Categoria categoria, @NotNull Prioridad prioridad) {}

    public record Asignacion(@NotNull Long responsableId) {}

    public record CambioEstado(@NotNull Estado estado) {}

    public record NuevoComentario(@NotBlank String texto) {}

    public record Avance(String acciones, String materiales) {}

    public record Evidencia(@NotBlank String ref) {}

    public record ResultadoImportacion(int importados, int omitidos, List<String> detalle) {}
}
