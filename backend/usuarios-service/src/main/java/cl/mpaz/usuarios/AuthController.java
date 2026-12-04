package cl.mpaz.usuarios;

import cl.mpaz.usuarios.Dtos.LoginSolicitud;
import cl.mpaz.usuarios.Dtos.SesionDto;
import cl.mpaz.usuarios.Dtos.UsuarioDto;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/auth")
public class AuthController {
    private final UsuarioRepository repo;
    private final BCryptPasswordEncoder codificador;
    private final JwtService jwt;

    public AuthController(UsuarioRepository repo, BCryptPasswordEncoder codificador, JwtService jwt) {
        this.repo = repo; this.codificador = codificador; this.jwt = jwt;
    }

    /** POST /api/auth/login  {usuario, clave} -> {token, usuario}. El usuario no distingue mayusculas ni espacios. */
    @PostMapping("/login")
    public SesionDto login(@Valid @RequestBody LoginSolicitud s) {
        Usuario u = repo.findByUsuario(s.usuario().trim().toLowerCase())
                .filter(x -> codificador.matches(s.clave(), x.claveHash))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Usuario o clave incorrectos"));
        return new SesionDto(jwt.crear(u), UsuarioDto.de(u));
    }
}
