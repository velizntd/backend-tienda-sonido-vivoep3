package cl.tienda.msregistro.service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.security.crypto.password.PasswordEncoder;

import cl.tienda.msregistro.client.UsuariosClient;
import cl.tienda.msregistro.dto.LoginRequest;
import cl.tienda.msregistro.dto.LoginResponse;
import cl.tienda.msregistro.dto.RegistroInternoRequest;
import cl.tienda.msregistro.dto.RegistroRequest;
import cl.tienda.msregistro.dto.RegistroResponse;
import cl.tienda.msregistro.dto.UsuarioInterno;
import cl.tienda.msregistro.exception.CredencialesInvalidasException;
import cl.tienda.msregistro.exception.DuplicadoException;
import cl.tienda.msregistro.exception.DatosInvalidosException;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class AuthServiceTest {

    private UsuariosClient usuariosClient;
    private PasswordEncoder passwordEncoder;
    private JwtService jwtService;
    private AuthService authService;

    @BeforeEach
    void configurar() {

        usuariosClient = mock(UsuariosClient.class);
        passwordEncoder = mock(PasswordEncoder.class);
        jwtService = mock(JwtService.class);

        authService = new AuthService(
                usuariosClient,
                passwordEncoder,
                jwtService);
    }

    private RegistroRequest datosRegistro() {

        return new RegistroRequest(
                "12.345.678-5",
                "Juan",
                "Perez",
                "cliente@ejemplo.cl",
                LocalDate.of(2000, 5, 10),
                "Metropolitana",
                "Santiago",
                "Calle Ejemplo 123",
                "Clave123");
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
    void debeRegistrarClienteCorrectamente() {

        when(passwordEncoder.encode("Clave123"))
                .thenReturn("hash-prueba");

        when(usuariosClient.registrar(any(RegistroInternoRequest.class)))
                .thenReturn(crearUsuario(true));

        RegistroResponse respuesta =
                authService.registrar(datosRegistro());

        ArgumentCaptor<RegistroInternoRequest> captor =
                ArgumentCaptor.forClass(RegistroInternoRequest.class);

        verify(usuariosClient).registrar(captor.capture());

        RegistroInternoRequest enviado = captor.getValue();

        assertEquals("123456785", enviado.rut());
        assertEquals("cliente@ejemplo.cl", enviado.correo());
        assertEquals("hash-prueba", enviado.passwordHash());

        assertEquals("USR-001", respuesta.id());
        assertEquals("cliente", respuesta.rol());
        assertEquals("cliente@ejemplo.cl", respuesta.correo());
    }

    @Test
    void debeRechazarRutDuplicado() {

        when(usuariosClient.registrar(any(RegistroInternoRequest.class)))
                .thenThrow(new DuplicadoException(
                        "El RUT ya se encuentra registrado"));

        DuplicadoException error = assertThrows(DuplicadoException.class,
                () -> authService.registrar(datosRegistro()));

        assertEquals("El RUT ya se encuentra registrado", error.getMessage());
    }

    @Test
    void debeRechazarCorreoDuplicado() {

        when(usuariosClient.registrar(any(RegistroInternoRequest.class)))
                .thenThrow(new DuplicadoException(
                        "El correo ya se encuentra registrado"));

        DuplicadoException error = assertThrows(DuplicadoException.class,
                () -> authService.registrar(datosRegistro()));

        assertEquals("El correo ya se encuentra registrado", error.getMessage());
    }

    @Test
    void debeRechazarRutInvalido() {

        RegistroRequest request = new RegistroRequest(
                "12.345.678-9",
                "Juan",
                "Perez",
                "cliente@ejemplo.cl",
                LocalDate.of(2000, 5, 10),
                "Metropolitana",
                "Santiago",
                "Calle Ejemplo 123",
                "Clave123");

        assertThrows(DatosInvalidosException.class,
                () -> authService.registrar(request));

        verifyNoInteractions(usuariosClient);
    }

    @Test
    void debeIniciarSesionCorrectamente() {

        UsuarioInterno usuario = crearUsuario(true);

        when(usuariosClient.buscarPorCorreo("cliente@ejemplo.cl"))
                .thenReturn(Optional.of(usuario));

        when(passwordEncoder.matches("Clave123", "hash-prueba"))
                .thenReturn(true);

        when(jwtService.generarToken("USR-001", "cliente"))
                .thenReturn("jwt-prueba");

        LoginResponse respuesta = authService.iniciarSesion(
                new LoginRequest("cliente@ejemplo.cl", "Clave123"));

        assertEquals("jwt-prueba", respuesta.accessToken());
        assertEquals("Bearer", respuesta.tokenType());
        assertEquals(900, respuesta.expiresIn());
        assertEquals("USR-001", respuesta.usuarioId());
        assertEquals("cliente", respuesta.rol());
    }

    @Test
    void debeRechazarContrasenaIncorrecta() {

        when(usuariosClient.buscarPorCorreo("cliente@ejemplo.cl"))
                .thenReturn(Optional.of(crearUsuario(true)));

        when(passwordEncoder.matches("Incorrecta", "hash-prueba"))
                .thenReturn(false);

        assertThrows(CredencialesInvalidasException.class,
                () -> authService.iniciarSesion(
                        new LoginRequest(
                                "cliente@ejemplo.cl",
                                "Incorrecta")));

        verifyNoInteractions(jwtService);
    }

    @Test
    void debeRechazarUsuarioDesactivado() {

        when(usuariosClient.buscarPorCorreo("cliente@ejemplo.cl"))
                .thenReturn(Optional.of(crearUsuario(false)));

        assertThrows(CredencialesInvalidasException.class,
                () -> authService.iniciarSesion(
                        new LoginRequest(
                                "cliente@ejemplo.cl",
                                "Clave123")));

        verifyNoInteractions(jwtService);
    }

    @Test
    void debeRechazarUsuarioInexistente() {

        when(usuariosClient.buscarPorCorreo("cliente@ejemplo.cl"))
                .thenReturn(Optional.empty());

        assertThrows(CredencialesInvalidasException.class,
                () -> authService.iniciarSesion(
                        new LoginRequest(
                                "cliente@ejemplo.cl",
                                "Clave123")));

        verifyNoInteractions(jwtService);
    }
}