package cl.duocuc.reservas.controller;

import cl.duocuc.reservas.dto.CancelacionRequest;
import cl.duocuc.reservas.dto.BloqueOcupado;
import cl.duocuc.reservas.dto.NuevaSolicitudRequest;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.core.io.Resource;
import org.springframework.http.MediaTypeFactory;
import org.springframework.http.ResponseEntity;
import cl.duocuc.reservas.dto.RechazoRequest;
import cl.duocuc.reservas.dto.ResultadoConfirmacion;
import cl.duocuc.reservas.model.EstadoSolicitud;
import cl.duocuc.reservas.model.Solicitud;
import cl.duocuc.reservas.service.ControlAsistenciaService;
import cl.duocuc.reservas.service.SolicitudService;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.time.LocalDate;
import java.util.Map;


@RestController
@RequestMapping("/api/solicitudes")
public class SolicitudController {

    private static final String GESTORES = "hasAnyRole('COORDINADOR','ADMIN')";
    private static final String RELATOR = "hasRole('RELATOR')";
    private final SolicitudService service;
    private final ControlAsistenciaService controlAsistencia;

    public SolicitudController(SolicitudService service, ControlAsistenciaService controlAsistencia) {
        this.service = service;
        this.controlAsistencia = controlAsistencia;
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

    @PutMapping("/{id}/cancelar-por-gestor")
    @PreAuthorize(GESTORES)
    public Solicitud cancelarPorGestor(@PathVariable Long id,
                                       @Valid @RequestBody CancelacionRequest body,
                                       @AuthenticationPrincipal Jwt jwt) {
        return service.cancelarPorGestor(id, idUsuario(jwt), body.motivo());
    }

    // Ejecutar a mano la revisión de reservas no utilizadas (para probar y para la presentación)
    @PostMapping("/revisar-no-utilizadas")
    @PreAuthorize(GESTORES)
    public Map<String, Integer> revisarNoUtilizadas() {
        return Map.of("marcadas", controlAsistencia.marcarNoUtilizadas());
    }

    // ---------- Relator (los agrega B aquí abajo) ----------
    @PostMapping
    @PreAuthorize(RELATOR)
    @ResponseStatus(HttpStatus.CREATED)
    public Solicitud crear(@Valid @RequestBody NuevaSolicitudRequest body, @AuthenticationPrincipal Jwt jwt) {
        return service.crear(body, idUsuario(jwt), jwt.getClaimAsString("nombre"));
    }

    @GetMapping("/mias")
    @PreAuthorize(RELATOR)
    public List<Solicitud> misSolicitudes(@AuthenticationPrincipal Jwt jwt) {
        return service.misSolicitudes(idUsuario(jwt));
    }

    // Horarios ocupados de un día (y opcionalmente de una sala): "Buscar espacios" y "Disponibilidad"
    @GetMapping("/ocupadas")
    @PreAuthorize("isAuthenticated()")
    public List<BloqueOcupado> ocupadas(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fecha,
            @RequestParam(required = false) Long espacioId) {
        return service.ocupadas(fecha, espacioId);
    }

    // Pendiente: se cancela al tiro. Confirmada: queda esperando al coordinador (regla de 24 horas)
    @PutMapping("/{id}/cancelar")
    @PreAuthorize(RELATOR)
    public Solicitud cancelar(@PathVariable Long id, @AuthenticationPrincipal Jwt jwt) {
        return service.cancelarPorRelator(id, idUsuario(jwt));
    }

    // Foto de inicio: confirma que el relator llegó a la sala (multipart/form-data, campo "foto")
    @PostMapping(value = "/{id}/confirmar-uso", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize(RELATOR)
    public Solicitud confirmarUso(@PathVariable Long id,
                                  @RequestParam("foto") MultipartFile foto,
                                  @AuthenticationPrincipal Jwt jwt) {
        return service.confirmarUso(id, idUsuario(jwt), foto);
    }

    // Foto de término: cómo quedó la sala al terminar (multipart/form-data, campo "foto")
    @PostMapping(value = "/{id}/foto-despues", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize(RELATOR)
    public Solicitud fotoDespues(@PathVariable Long id,
                                 @RequestParam("foto") MultipartFile foto,
                                 @AuthenticationPrincipal Jwt jwt) {
        return service.registrarFotoDespues(id, idUsuario(jwt), foto);
    }

    // Ver una foto ("antes" o "despues"): el relator solo las de sus reservas; coordinador y admin, todas
    @GetMapping("/{id}/foto/{momento}")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<Resource> verFoto(@PathVariable Long id,
                                            @PathVariable String momento,
                                            @AuthenticationPrincipal Jwt jwt) {
        String rol = jwt.getClaimAsString("rol");
        boolean esGestor = "COORDINADOR".equals(rol) || "ADMIN".equals(rol);
        Resource foto = service.foto(id, momento, idUsuario(jwt), esGestor);
        return ResponseEntity.ok()
                .contentType(MediaTypeFactory.getMediaType(foto).orElse(MediaType.APPLICATION_OCTET_STREAM))
                .body(foto);
    }

    // El "sub" del token es el id del usuario que hace la petición
    private Long idUsuario(Jwt jwt) {
        return Long.valueOf(jwt.getSubject());
    }
}