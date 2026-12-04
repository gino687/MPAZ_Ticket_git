package cl.mpaz.tickets;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.server.ResponseStatusException;

import java.util.Optional;

/** Consulta al microservicio de usuarios (GET /api/usuarios/{id}) reenviando el mismo token de sesion. */
@Component
public class UsuariosClient {
    public record UsuarioRemoto(Long id, String nombre, String cargo, Rol rol, String usuario) {}

    private final RestClient http;

    public UsuariosClient(@Value("${app.usuarios.url}") String url) {
        SimpleClientHttpRequestFactory f = new SimpleClientHttpRequestFactory();
        f.setConnectTimeout(10_000);
        f.setReadTimeout(60_000);   // en el plan gratuito de Render el servicio puede tardar en "despertar"
        this.http = RestClient.builder().baseUrl(url).requestFactory(f).build();
    }

    public Optional<UsuarioRemoto> obtener(long id, String token) {
        try {
            return Optional.ofNullable(http.get().uri("/api/usuarios/{id}", id)
                    .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                    .retrieve().body(UsuarioRemoto.class));
        } catch (HttpClientErrorException.NotFound e) {
            return Optional.empty();
        } catch (RestClientException e) {
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "No se pudo consultar el servicio de usuarios");
        }
    }
}
