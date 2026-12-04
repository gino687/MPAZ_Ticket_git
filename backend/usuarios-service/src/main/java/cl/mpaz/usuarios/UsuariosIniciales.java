package cl.mpaz.usuarios;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Primera vez que arranca con la base vacia: crea los 5 usuarios que ya existian en la app (mismos ids,
 * nombres, cargos y roles) para poder iniciar sesion. Su clave es CLAVE_INICIAL (por defecto 1234).
 */
@Component
public class UsuariosIniciales implements CommandLineRunner {
    private final UsuarioRepository repo;
    private final BCryptPasswordEncoder codificador;
    private final String claveInicial;

    public UsuariosIniciales(UsuarioRepository repo, BCryptPasswordEncoder codificador,
                             @Value("${app.clave-inicial:1234}") String claveInicial) {
        this.repo = repo; this.codificador = codificador; this.claveInicial = claveInicial;
    }

    @Override
    public void run(String... args) {
        if (repo.count() > 0) return;
        String hash = codificador.encode(claveInicial);
        repo.saveAll(List.of(
                new Usuario(1L, "Ana Rojas", "Profesora", Rol.SOLICITANTE, "ana", hash),
                new Usuario(2L, "Luis Soto", "Secretario", Rol.SOLICITANTE, "luis", hash),
                new Usuario(3L, "Carla Muñoz", "Encargada de TI", Rol.ADMINISTRADOR, "admin", hash),
                new Usuario(4L, "Pedro Díaz", "Auxiliar de mantención", Rol.RESPONSABLE, "pedro", hash),
                new Usuario(5L, "Marta Vega", "Técnico de TI", Rol.RESPONSABLE, "tecnico", hash)));
        repo.ajustarSecuencia();
    }
}
