package cl.tienda.msusuarios.dto;

import java.time.LocalDate;
import java.time.LocalDateTime;

import cl.tienda.msusuarios.model.Usuario;

public record UsuarioInternoResponse(
        String id,
        String rut,
        String nombre,
        String apellidos,
        String correo,
        LocalDate fechaNacimiento,
        String region,
        String comuna,
        String direccion,
        String rol,
        boolean activo,
        LocalDateTime fechaRegistro,
        String passwordHash) {

    public static UsuarioInternoResponse desde(Usuario usuario) {
        return new UsuarioInternoResponse(
                usuario.getId(),
                usuario.getRut(),
                usuario.getNombre(),
                usuario.getApellidos(),
                usuario.getCorreo(),
                usuario.getFechaNacimiento(),
                usuario.getRegion(),
                usuario.getComuna(),
                usuario.getDireccion(),
                usuario.getRol(),
                usuario.isActivo(),
                usuario.getFechaRegistro(),
                usuario.getPasswordHash());
    }
}
