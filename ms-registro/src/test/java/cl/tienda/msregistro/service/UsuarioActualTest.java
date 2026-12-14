package cl.tienda.msregistro.service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.password.PasswordEncoder;

import cl.tienda.msregistro.client.UsuariosClient;
import cl.tienda.msregistro.dto.UsuarioInterno;
import cl.tienda.msregistro.dto.UsuarioResponse;
import cl.tienda.msregistro.exception.CredencialesInvalidasException;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class UsuarioActualTest {

    private UsuariosClient usuariosClient;
    private AuthService authService;

    @BeforeEach
    void configurar() {

        usuariosClient = mock(UsuariosClient.class);

        PasswordEncoder passwordEncoder =
                mock(PasswordEncoder.class);

        JwtService jwtService = mock(JwtService.class);

        authService = new AuthService(
                usuariosClient,
                passwordEncoder,
                jwtService);
    }

    private UsuarioInterno crearUsuario(boolean activo) {

        return new UsuarioInterno(
                "USR-001",
                "123456785",
                "Juan",
                "Perez",
                "cliente@ejemplo.cl",
                LocalDate.of(2000, 5, 10),
                "Metropolitana",
                "Santiago",
                "Calle Ejemplo 123",
                "cliente",
                activo,
                LocalDateTime.now(),
                "hash-prueba");
    }

    @Test
    void debeObtenerUsuarioActual() {

        when(usuariosClient.buscarPorId("USR-001"))
                .thenReturn(Optional.of(crearUsuario(true)));

        UsuarioResponse respuesta =
                authService.obtenerUsuarioActual("USR-001");

        assertEquals("USR-001", respuesta.id());
        assertEquals("Juan", respuesta.nombre());
        assertEquals("cliente@ejemplo.cl", respuesta.correo());
        assertEquals("cliente", respuesta.rol());
        assertTrue(respuesta.activo());

        verify(usuariosClient).buscarPorId("USR-001");
    }

    @Test
    void debeRechazarUsuarioInexistente() {

        when(usuariosClient.buscarPorId("USR-999"))
                .thenReturn(Optional.empty());

        assertThrows(CredencialesInvalidasException.class,
                () -> authService.obtenerUsuarioActual("USR-999"));
    }

    @Test
    void debeRechazarUsuarioDesactivado() {

        when(usuariosClient.buscarPorId("USR-001"))
                .thenReturn(Optional.of(crearUsuario(false)));

        assertThrows(CredencialesInvalidasException.class,
                () -> authService.obtenerUsuarioActual("USR-001"));
    }
}