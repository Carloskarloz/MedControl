
package cl.medcontrol.backend.model;

import java.time.LocalDateTime;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

@Entity
@Table(name = "registro_dosis")
public class RegistroDosis {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotNull(message = "El horario de dosis es obligatorio")
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "horario_dosis_id", nullable = false)
    private HorarioDosis horarioDosis;

    @NotNull(message = "La fecha y hora programadas son obligatorias")
    @Column(name = "fecha_hora_programada", nullable = false)
    private LocalDateTime fechaHoraProgramada;

    @Column(name = "fecha_hora_real")
    private LocalDateTime fechaHoraReal;

    @NotBlank(message = "El estado de la dosis es obligatorio")
    @Size(max = 20)
    @Column(nullable = false, length = 20)
    private String estado = "PENDIENTE";

    public RegistroDosis() {
    }

    public RegistroDosis(
            HorarioDosis horarioDosis,
            LocalDateTime fechaHoraProgramada,
            LocalDateTime fechaHoraReal,
            String estado) {
        this.horarioDosis = horarioDosis;
        this.fechaHoraProgramada = fechaHoraProgramada;
        this.fechaHoraReal = fechaHoraReal;
        this.estado = estado;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public HorarioDosis getHorarioDosis() {
        return horarioDosis;
    }

    public void setHorarioDosis(HorarioDosis horarioDosis) {
        this.horarioDosis = horarioDosis;
    }

    public LocalDateTime getFechaHoraProgramada() {
        return fechaHoraProgramada;
    }

    public void setFechaHoraProgramada(LocalDateTime fechaHoraProgramada) {
        this.fechaHoraProgramada = fechaHoraProgramada;
    }

    public LocalDateTime getFechaHoraReal() {
        return fechaHoraReal;
    }

    public void setFechaHoraReal(LocalDateTime fechaHoraReal) {
        this.fechaHoraReal = fechaHoraReal;
    }

    public String getEstado() {
        return estado;
    }

    public void setEstado(String estado) {
        this.estado = estado;
    }
}