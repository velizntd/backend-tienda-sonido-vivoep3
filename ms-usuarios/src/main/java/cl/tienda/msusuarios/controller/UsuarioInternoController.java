package cl.tienda.msusuarios.controller;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import cl.tienda.msusuarios.dto.RegistroInternoRequest;
import cl.tienda.msusuarios.dto.UsuarioInternoResponse;
import cl.tienda.msusuarios.service.UsuarioService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;

@RestController
@RequestMapping("/api/usuarios/interno")
@Tag(name = "Usuarios internos", description = "Uso exclusivo de ms-registro. Requiere la cabecera X-Internal-Service-Key.")
public class UsuarioInternoController {

    private final UsuarioService usuarioService;

    public UsuarioInternoController(UsuarioService usuarioService) {
        this.usuarioService = usuarioService;
    }

    @PostMapping("/registro")
    @Operation(summary = "Registrar cliente desde ms-registro")
    public ResponseEntity<UsuarioInternoResponse> registrar(@RequestBody RegistroInternoRequest datos) {
        return ResponseEntity.status(HttpStatus.CREATED).body(usuarioService.registrarCliente(datos));
    }

    @GetMapping("/correo")
    @Operation(summary = "Buscar usuario por correo para iniciar sesión")
    public UsuarioInternoResponse buscarPorCorreo(@RequestParam("correo") String correo) {
        return usuarioService.buscarInternoPorCorreo(correo);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Buscar usuario por id para validar la sesión")
    public UsuarioInternoResponse buscarPorId(@PathVariable("id") String id) {
        return usuarioService.buscarInternoPorId(id);
    }
}
