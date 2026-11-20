package cl.duocuc.reservas.model;

import jakarta.persistence.*;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "solicitudes", indexes = {
        @Index(columnList = "espacio_id, fecha"),
        @Index(columnList = "relator_id"),
        @Index(columnList = "estado")
})
public class Solicitud {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false)
    @JoinColumn(name = "espacio_id")
    private Espacio espacio;

    @Column(name = "relator_id", nullable = false)
    private Long relatorId;

    @Column(length = 100)
    private String relatorNombre;

    @Column(nullable = false)
    private LocalDate fecha;

    private int moduloInicio;

    private int moduloFin;

    @Column(nullable = false, length = 150)
    private String actividad;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30, columnDefinition = "varchar(30)")
    private EstadoSolicitud estado = EstadoSolicitud.PENDIENTE;

    private String motivo;

    private Long gestionadaPorId;

    private LocalDateTime creadaEn;

    private String fotoAntes;

    private String fotoDespues;

    @PrePersist
    void alCrear() {
        if (creadaEn == null) {
            creadaEn = LocalDateTime.now();
        }
    }

    public Solicitud() {}

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Espacio getEspacio() { return espacio; }
    public void setEspacio(Espacio espacio) { this.espacio = espacio; }

    public Long getRelatorId() { return relatorId; }
    public void setRelatorId(Long relatorId) { this.relatorId = relatorId; }

    public String getRelatorNombre() { return relatorNombre; }
    public void setRelatorNombre(String relatorNombre) { this.relatorNombre = relatorNombre; }

    public LocalDate getFecha() { return fecha; }
    public void setFecha(LocalDate fecha) { this.fecha = fecha; }

    public int getModuloInicio() { return moduloInicio; }
    public void setModuloInicio(int moduloInicio) { this.moduloInicio = moduloInicio; }

    public int getModuloFin() { return moduloFin; }
    public void setModuloFin(int moduloFin) { this.moduloFin = moduloFin; }

    public String getActividad() { return actividad; }
    public void setActividad(String actividad) { this.actividad = actividad; }

    public EstadoSolicitud getEstado() { return estado; }
    public void setEstado(EstadoSolicitud estado) { this.estado = estado; }

    public String getMotivo() { return motivo; }
    public void setMotivo(String motivo) { this.motivo = motivo; }

    public Long getGestionadaPorId() { return gestionadaPorId; }
    public void setGestionadaPorId(Long gestionadaPorId) { this.gestionadaPorId = gestionadaPorId; }

    public LocalDateTime getCreadaEn() { return creadaEn; }
    public void setCreadaEn(LocalDateTime creadaEn) { this.creadaEn = creadaEn; }

    public String getFotoAntes() { return fotoAntes; }
    public void setFotoAntes(String fotoAntes) { this.fotoAntes = fotoAntes; }

    public String getFotoDespues() { return fotoDespues; }
    public void setFotoDespues(String fotoDespues) { this.fotoDespues = fotoDespues; }
}