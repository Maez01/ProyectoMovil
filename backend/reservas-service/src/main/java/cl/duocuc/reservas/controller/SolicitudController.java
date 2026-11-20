package cl.duocuc.reservas.controller;

import cl.duocuc.reservas.dto.RechazoRequest;
import cl.duocuc.reservas.dto.ResultadoConfirmacion;
import cl.duocuc.reservas.model.EstadoSolicitud;
import cl.duocuc.reservas.model.Solicitud;
import cl.duocuc.reservas.service.SolicitudService;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/solicitudes")
public class SolicitudController {

    private static final String GESTORES = "hasAnyRole('COORDINADOR','ADMIN')";

    private final SolicitudService service;

    public SolicitudController(SolicitudService service) {
        this.service = service;
    }

    // ---------- Coordinador / Admin ----------

    @GetMapping
    @PreAuthorize(GESTORES)
    public List<Solicitud> listar(@RequestParam(required = false) EstadoSolicitud estado) {
        return service.listar(estado);
    }

    @GetMapping("/{id}")
    @PreAuthorize(GESTORES)
    public Solicitud obtener(@PathVariable Long id) {
        return service.obtener(id);
    }

    @PutMapping("/{id}/confirmar")
    @PreAuthorize(GESTORES)
    public ResultadoConfirmacion confirmar(@PathVariable Long id, @AuthenticationPrincipal Jwt jwt) {
        return service.confirmar(id, idUsuario(jwt));
    }

    @PutMapping("/{id}/resolver-conflictos")
    @PreAuthorize(GESTORES)
    public List<Solicitud> resolverConflictos(@PathVariable Long id,
                                              @RequestParam boolean rechazar,
                                              @AuthenticationPrincipal Jwt jwt) {
        return service.resolverConflictos(id, rechazar, idUsuario(jwt));
    }

    @PutMapping("/{id}/rechazar")
    @PreAuthorize(GESTORES)
    public Solicitud rechazar(@PathVariable Long id,
                              @Valid @RequestBody RechazoRequest body,
                              @AuthenticationPrincipal Jwt jwt) {
        return service.rechazar(id, idUsuario(jwt), body.motivo());
    }

    @PutMapping("/{id}/aprobar-cancelacion")
    @PreAuthorize(GESTORES)
    public Solicitud aprobarCancelacion(@PathVariable Long id, @AuthenticationPrincipal Jwt jwt) {
        return service.aprobarCancelacion(id, idUsuario(jwt));
    }

    @PutMapping("/{id}/rechazar-cancelacion")
    @PreAuthorize(GESTORES)
    public Solicitud rechazarCancelacion(@PathVariable Long id, @AuthenticationPrincipal Jwt jwt) {
        return service.rechazarCancelacion(id, idUsuario(jwt));
    }

    // ---------- Relator (los agrega B aquí abajo) ----------

    // El "sub" del token es el id del usuario que hace la petición
    private Long idUsuario(Jwt jwt) {
        return Long.valueOf(jwt.getSubject());
    }
}