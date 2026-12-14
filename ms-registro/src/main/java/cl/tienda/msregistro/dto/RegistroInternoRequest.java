package cl.tienda.msregistro.dto;

import java.time.LocalDate;

public record RegistroInternoRequest(
        String rut,
        String nombre,
        String apellidos,
        String correo,
        LocalDate fechaNacimiento,
        String region,
        String comuna,
        String direccion,
        String passwordHash) {
}
