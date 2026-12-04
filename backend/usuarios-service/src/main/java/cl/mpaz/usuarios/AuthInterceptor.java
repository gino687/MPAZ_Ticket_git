package cl.mpaz.usuarios;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

import java.io.IOException;

/** Exige "Authorization: Bearer <token>" en todas las rutas /api (excepto el login). */
@Component
public class AuthInterceptor implements HandlerInterceptor {
    private final JwtService jwt;

    public AuthInterceptor(JwtService jwt) { this.jwt = jwt; }

    @Override
    public boolean preHandle(HttpServletRequest req, HttpServletResponse res, Object handler) throws IOException {
        if ("OPTIONS".equals(req.getMethod())) return true;
        String cabecera = req.getHeader("Authorization");
        if (cabecera == null || !cabecera.startsWith("Bearer ")) {
            res.sendError(401, "Debe iniciar sesion");
            return false;
        }
        try {
            req.setAttribute("sesion", jwt.leer(cabecera.substring(7)));
            return true;
        } catch (Exception e) {
            res.sendError(401, "Sesion invalida o vencida");
            return false;
        }
    }
}
