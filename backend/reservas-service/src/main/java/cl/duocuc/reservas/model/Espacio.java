package cl.duocuc.reservas.model;

import jakarta.persistence.*;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;

@Entity
@Table(name = "espacios")
public class Espacio {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotBlank(message = "El código es obligatorio")
    @Column(nullable = false, unique = true, length = 20)
    private String codigo;

    @NotBlank(message = "La zona es obligatoria")
    @Column(nullable = false, length = 60)
    private String zona;

    @Min(value = 1, message = "La capacidad debe ser al menos 1")
    private int capacidad;

    private boolean tieneProyector;

    @Min(value = 0, message = "La cantidad de computadores no puede ser negativa")
    private int cantidadComputadores;

    private boolean tieneClimatizacion;

    private boolean activo = true;

    public Espacio() {}

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getCodigo() { return codigo; }
    public void setCodigo(String codigo) { this.codigo = codigo; }

    public String getZona() { return zona; }
    public void setZona(String zona) { this.zona = zona; }

    public int getCapacidad() { return capacidad; }
    public void setCapacidad(int capacidad) { this.capacidad = capacidad; }

    public boolean isTieneProyector() { return tieneProyector; }
    public void setTieneProyector(boolean tieneProyector) { this.tieneProyector = tieneProyector; }

    public int getCantidadComputadores() { return cantidadComputadores; }
    public void setCantidadComputadores(int cantidadComputadores) { this.cantidadComputadores = cantidadComputadores; }

    public boolean isTieneClimatizacion() { return tieneClimatizacion; }
    public void setTieneClimatizacion(boolean tieneClimatizacion) { this.tieneClimatizacion = tieneClimatizacion; }

    public boolean isActivo() { return activo; }
    public void setActivo(boolean activo) { this.activo = activo; }
}