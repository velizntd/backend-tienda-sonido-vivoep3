package cl.tienda.msregistro.service;

import java.util.Locale;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import cl.tienda.msregistro.client.UsuariosClient;
import cl.tienda.msregistro.dto.LoginRequest;
import cl.tienda.msregistro.dto.LoginResponse;
import cl.tienda.msregistro.dto.RegistroRequest;
import cl.tienda.msregistro.dto.RegistroInternoRequest;
import cl.tienda.msregistro.dto.RegistroResponse;
import cl.tienda.msregistro.dto.UsuarioInterno;
import cl.tienda.msregistro.dto.UsuarioResponse;

import cl.tienda.msregistro.exception.CredencialesInvalidasException;

@Service
public class AuthService {

    private final UsuariosClient usuariosClient;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    public AuthService(
            UsuariosClient usuariosClient,
            PasswordEncoder passwordEncoder,
            JwtService jwtService) {

        this.usuariosClient = usuariosClient;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
    }

    public RegistroResponse registrar(RegistroRequest request) {

        String rut = RutUtil.normalizar(request.rut());

        String correo = request.correo()
                .trim()
                .toLowerCase(Locale.ROOT);

        UsuarioInterno usuario = usuariosClient.registrar(
                new RegistroInternoRequest(
                        rut,
                        request.nombre().trim(),
                        request.apellidos().trim(),
                        correo,
                        request.fechaNacimiento(),
                        request.region().trim(),
                        request.comuna().trim(),
                        request.direccion().trim(),
                        passwordEncoder.encode(request.contrasena())));

        return new RegistroResponse(
                usuario.id(),
                usuario.nombre(),
                usuario.correo(),
                usuario.rol(),
                "Usuario registrado correctamente");
    }

    public LoginResponse iniciarSesion(LoginRequest request) {

        String correo = request.correo()
                .trim()
                .toLowerCase(Locale.ROOT);

        UsuarioInterno usuario = usuariosClient
                .buscarPorCorreo(correo)
                .orElseThrow(CredencialesInvalidasException::new);

        if (!usuario.activo()) {
            throw new CredencialesInvalidasException();
        }

        if (!passwordEncoder.matches(
                request.contrasena(),
                usuario.passwordHash())) {

            throw new CredencialesInvalidasException();
        }

        String token = jwtService.generarToken(
                usuario.id(),
                usuario.rol());

        return new LoginResponse(
                token,
                "Bearer",
                900,
                usuario.id(),
                usuario.rol());
    }

    public UsuarioResponse obtenerUsuarioActual(String usuarioId) {

        UsuarioInterno usuario = usuariosClient
                .buscarPorId(usuarioId)
                .orElseThrow(CredencialesInvalidasException::new);

        if (!usuario.activo()) {
            throw new CredencialesInvalidasException();
        }

        return new UsuarioResponse(
                usuario.id(),
                usuario.rut(),
                usuario.nombre(),
                usuario.apellidos(),
                usuario.correo(),
                usuario.fechaNacimiento(),
                usuario.region(),
                usuario.comuna(),
                usuario.direccion(),
                usuario.rol(),
                usuario.activo(),
                usuario.fechaRegistro());
    }
}