package cl.mpaz.tickets;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;

/** Solo VALIDA tokens (los emite usuarios-service con el mismo JWT_SECRET). */
@Service
public class JwtService {
    private final SecretKey clave;

    public JwtService(@Value("${app.jwt.secret}") String secreto) {
        byte[] bytes = secreto.getBytes(StandardCharsets.UTF_8);
        if (bytes.length < 32) throw new IllegalStateException("JWT_SECRET debe tener al menos 32 caracteres");
        this.clave = Keys.hmacShaKeyFor(bytes);
    }

    public Sesion leer(String token) {
        Claims c = Jwts.parser().verifyWith(clave).build().parseSignedClaims(token).getPayload();
        return new Sesion(Long.parseLong(c.getSubject()), c.get("nombre", String.class), c.get("cargo", String.class),
                Rol.valueOf(c.get("rol", String.class)), token);
    }
}
