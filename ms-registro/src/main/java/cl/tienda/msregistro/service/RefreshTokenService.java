package cl.tienda.msregistro.service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.Base64;
import java.util.HexFormat;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import cl.tienda.msregistro.client.UsuariosClient;
import cl.tienda.msregistro.dto.LoginResponse;
import cl.tienda.msregistro.dto.UsuarioInterno;
import cl.tienda.msregistro.exception.CredencialesInvalidasException;
import cl.tienda.msregistro.model.RefreshToken;
import cl.tienda.msregistro.repository.RefreshTokenRepository;

@Service
public class RefreshTokenService {

    private static final int DURACION_DIAS = 7;

    private final SecureRandom secureRandom = new SecureRandom();

    private final RefreshTokenRepository refreshTokenRepository;
    private final UsuariosClient usuariosClient;
    private final JwtService jwtService;

    public RefreshTokenService(
            RefreshTokenRepository refreshTokenRepository,
            UsuariosClient usuariosClient,
            JwtService jwtService) {

        this.refreshTokenRepository = refreshTokenRepository;
        this.usuariosClient = usuariosClient;
        this.jwtService = jwtService;
    }

    @Transactional
    public String generarToken(String usuarioId) {

        UsuarioInterno usuario = usuariosClient
                .buscarPorId(usuarioId)
                .orElseThrow(CredencialesInvalidasException::new);

        if (!usuario.activo()) {
            throw new CredencialesInvalidasException();
        }

        return crearToken(usuario.id());
    }

    private String crearToken(String usuarioId) {

        byte[] bytes = new byte[32];

        secureRandom.nextBytes(bytes);

        String tokenOriginal = Base64.getUrlEncoder()
                .withoutPadding()
                .encodeToString(bytes);

        LocalDateTime ahora = LocalDateTime.now(ZoneOffset.UTC);

        RefreshToken refreshToken = new RefreshToken();

        refreshToken.setId(UUID.randomUUID().toString());
        refreshToken.setUsuarioId(usuarioId);
        refreshToken.setTokenHash(calcularHash(tokenOriginal));
        refreshToken.setFechaCreacion(ahora);
        refreshToken.setFechaExpiracion(
                ahora.plusDays(DURACION_DIAS));
        refreshToken.setRevocado(false);

        refreshTokenRepository.save(refreshToken);

        return tokenOriginal;
    }

    @Transactional
    public SesionRenovada renovarToken(String tokenOriginal) {

        if (tokenOriginal == null || tokenOriginal.isBlank()) {
            throw new CredencialesInvalidasException();
        }

        RefreshToken token = refreshTokenRepository
                .findByTokenHash(calcularHash(tokenOriginal))
                .orElseThrow(CredencialesInvalidasException::new);

        LocalDateTime ahora = LocalDateTime.now(ZoneOffset.UTC);

        if (token.isRevocado()
                || !token.getFechaExpiracion().isAfter(ahora)) {

            throw new CredencialesInvalidasException();
        }

        UsuarioInterno usuario = usuariosClient
                .buscarPorId(token.getUsuarioId())
                .orElseThrow(CredencialesInvalidasException::new);

        if (!usuario.activo()) {
            throw new CredencialesInvalidasException();
        }

        token.setRevocado(true);

        refreshTokenRepository.save(token);

        String nuevoRefreshToken = crearToken(usuario.id());

        String nuevoAccessToken = jwtService.generarToken(
                usuario.id(),
                usuario.rol());

        LoginResponse respuesta = new LoginResponse(
                nuevoAccessToken,
                "Bearer",
                900,
                usuario.id(),
                usuario.rol());

        return new SesionRenovada(
                respuesta,
                nuevoRefreshToken);
    }

    @Transactional
    public void revocarToken(String tokenOriginal) {

        if (tokenOriginal == null || tokenOriginal.isBlank()) {
            return;
        }

        refreshTokenRepository
                .findByTokenHash(calcularHash(tokenOriginal))
                .ifPresent(token -> {

                    token.setRevocado(true);

                    refreshTokenRepository.save(token);
                });
    }

    private String calcularHash(String token) {

        try {

            MessageDigest digest =
                    MessageDigest.getInstance("SHA-256");

            byte[] hash = digest.digest(
                    token.getBytes(StandardCharsets.UTF_8));

            return HexFormat.of().formatHex(hash);

        } catch (NoSuchAlgorithmException ex) {

            throw new IllegalStateException(
                    "No fue posible calcular el hash", ex);
        }
    }

    public record SesionRenovada(
            LoginResponse respuesta,
            String refreshToken) {
    }
}