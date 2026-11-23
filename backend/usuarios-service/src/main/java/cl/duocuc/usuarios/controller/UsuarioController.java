package cl.duocuc.usuarios.controller;

import cl.duocuc.usuarios.dto.LoginRequest;
import cl.duocuc.usuarios.dto.LoginResponse;
import cl.duocuc.usuarios.dto.RefreshRequest;
import cl.duocuc.usuarios.dto.UsuarioDto;
import cl.duocuc.usuarios.dto.UsuarioRequest;
import cl.duocuc.usuarios.model.Rol;
import cl.duocuc.usuarios.service.UsuarioService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/usuarios")
public class UsuarioController {

    private final UsuarioService service;

    public UsuarioController(UsuarioService service) {
        this.service = service;
    }

    @PostMapping("/login")
    public LoginResponse login(@Valid @RequestBody LoginRequest datos) {
        return service.login(datos.correo(), datos.clave());
    }

    // Pide un access token nuevo con el refresh token (sin volver a escribir la contraseña)
    @PostMapping("/refrescar")
    public LoginResponse refrescar(@Valid @RequestBody RefreshRequest datos) {
        return service.refrescar(datos.refreshToken());
    }

    // Cierra la sesión de este dispositivo
    @PostMapping("/logout")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void logout(@Valid @RequestBody RefreshRequest datos) {
        service.cerrarSesion(datos.refreshToken());
    }

    // Datos del usuario dueño del token (sub = id)
    @GetMapping("/yo")
    public UsuarioDto yo(@AuthenticationPrincipal Jwt jwt) {
        return service.obtener(Long.valueOf(jwt.getSubject()));
    }

    @GetMapping
    public List<UsuarioDto> listar(@RequestParam(required = false) Rol rol) {
        return service.listar(rol);
    }

    @GetMapping("/{id}")
    public UsuarioDto obtener(@PathVariable Long id) {
        return service.obtener(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public UsuarioDto crear(@Valid @RequestBody UsuarioRequest datos) {
        return service.crear(datos);
    }

    @PutMapping("/{id}")
    public UsuarioDto actualizar(@PathVariable Long id, @Valid @RequestBody UsuarioRequest datos) {
        return service.actualizar(id, datos);
    }

    @PatchMapping("/{id}/activo")
    public UsuarioDto cambiarActivo(@PathVariable Long id, @RequestParam boolean valor) {
        return service.cambiarActivo(id, valor);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void eliminar(@PathVariable Long id) {
        service.eliminar(id);
    }
}