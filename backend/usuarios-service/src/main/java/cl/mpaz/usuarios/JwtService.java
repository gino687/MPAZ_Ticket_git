package cl.mpaz.usuarios;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;

/** Crea y valida los tokens de sesion (JWT firmado con HS256). */
@Service
public class JwtService {
    private final SecretKey clave;
    private final long horas;

    public JwtService(@Value("${app.jwt.secret}") String secreto, @Value("${app.jwt.horas:8}") long horas) {
        byte[] bytes = secreto.getBytes(StandardCharsets.UTF_8);
        if (bytes.length < 32) throw new IllegalStateException("JWT_SECRET debe tener al menos 32 caracteres");
        this.clave = Keys.hmacShaKeyFor(bytes);
        this.horas = horas;
    }

    public String crear(Usuario u) {
        long ahora = System.currentTimeMillis();
        return Jwts.builder()
                .subject(String.valueOf(u.id))
                .claim("nombre", u.nombre)
                .claim("cargo", u.cargo)
                .claim("rol", u.rol.name())
                .issuedAt(new Date(ahora))
                .expiration(new Date(ahora + horas * 3_600_000L))
                .signWith(clave)
                .compact();
    }

    public Sesion leer(String token) {
        Claims c = Jwts.parser().verifyWith(clave).build().parseSignedClaims(token).getPayload();
        return new Sesion(Long.parseLong(c.getSubject()), c.get("nombre", String.class), c.get("cargo", String.class),
                Rol.valueOf(c.get("rol", String.class)), token);
    }
}
