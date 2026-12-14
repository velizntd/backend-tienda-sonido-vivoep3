package cl.tienda.msregistro.client;

import java.time.Duration;
import java.util.Map;
import java.util.Optional;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;

import cl.tienda.msregistro.dto.RegistroInternoRequest;
import cl.tienda.msregistro.dto.UsuarioInterno;
import cl.tienda.msregistro.exception.DuplicadoException;

@Component
public class UsuariosClient {

    private final RestClient restClient;

    private final String claveInterna;

    public UsuariosClient(

            @Value("${app.usuarios.internal-url}")
            String url,

            @Value("${app.internal-service-key}")
            String claveInterna) {

        this.claveInterna = claveInterna;

        SimpleClientHttpRequestFactory factory =
                new SimpleClientHttpRequestFactory();

        factory.setConnectTimeout(Duration.ofSeconds(3));

        factory.setReadTimeout(Duration.ofSeconds(10));

        this.restClient = RestClient.builder()
                .baseUrl(url)
                .requestFactory(factory)
                .build();
    }

    public UsuarioInterno registrar(RegistroInternoRequest request) {

        try {

            return restClient.post()

                    .uri("/api/usuarios/interno/registro")

                    .header(
                            "X-Internal-Service-Key",
                            claveInterna)

                    .contentType(MediaType.APPLICATION_JSON)

                    .body(request)

                    .retrieve()

                    .body(UsuarioInterno.class);

        } catch (RestClientResponseException ex) {

            if (ex.getStatusCode().value() == 409) {

                throw new DuplicadoException(leerMensaje(ex));
            }

            throw new IllegalStateException(
                    "No fue posible comunicarse con ms-usuarios", ex);

        } catch (RestClientException ex) {

            throw new IllegalStateException(
                    "No fue posible comunicarse con ms-usuarios", ex);
        }
    }

    public Optional<UsuarioInterno> buscarPorCorreo(String correo) {

        return buscar("/api/usuarios/interno/correo?correo={correo}", correo);
    }

    public Optional<UsuarioInterno> buscarPorId(String id) {

        return buscar("/api/usuarios/interno/{id}", id);
    }

    private Optional<UsuarioInterno> buscar(String uri, String valor) {

        try {

            return Optional.ofNullable(
                    restClient.get()

                    .uri(uri, valor)

                    .header(
                            "X-Internal-Service-Key",
                            claveInterna)

                    .retrieve()

                    .body(UsuarioInterno.class));

        } catch (RestClientResponseException ex) {

            if (ex.getStatusCode().value() == 404) {

                return Optional.empty();
            }

            throw new IllegalStateException(
                    "No fue posible comunicarse con ms-usuarios", ex);

        } catch (RestClientException ex) {

            throw new IllegalStateException(
                    "No fue posible comunicarse con ms-usuarios", ex);
        }
    }

    private String leerMensaje(RestClientResponseException ex) {

        try {

            Map<?, ?> error = ex.getResponseBodyAs(Map.class);

            if (error != null && error.get("mensaje") != null) {

                return error.get("mensaje").toString();
            }

        } catch (RuntimeException errorJson) {

            return "El usuario ya se encuentra registrado";
        }

        return "El usuario ya se encuentra registrado";
    }
}
