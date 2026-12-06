package cl.mpaz.usuarios;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.Optional;

public interface UsuarioRepository extends JpaRepository<Usuario, Long> {
    Optional<Usuario> findByUsuario(String usuario);

    @Query(value = "SELECT nextval('usuarios.usuarios_id_seq')", nativeQuery = true)
    long siguienteId();

    /** Deja la secuencia en el mayor id existente (necesario despues de importar con ids propios). */
    @Query(value = "SELECT setval('usuarios.usuarios_id_seq', GREATEST((SELECT COALESCE(MAX(id), 1) FROM usuarios.usuarios), 1))", nativeQuery = true)
    long ajustarSecuencia();
}
