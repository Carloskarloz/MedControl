
package cl.medcontrol.backend.model;

import java.time.LocalTime;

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
@Table(name = "horarios_dosis")
public class HorarioDosis {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotNull(message = "El medicamento del tratamiento es obligatorio")
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "tratamiento_medicamento_id", nullable = false)
    private TratamientoMedicamento tratamientoMedicamento;

    @NotNull(message = "La hora programada es obligatoria")
    @Column(name = "hora_programada", nullable = false)
    private LocalTime horaProgramada;

    @NotBlank(message = "Los días de la semana son obligatorios")
    @Size(max = 30)
    @Column(name = "dias_semana", nullable = false, length = 30)
    private String diasSemana;

    @Column(nullable = false)
    private boolean activo = true;

    public HorarioDosis() {
    }

    public HorarioDosis(
            TratamientoMedicamento tratamientoMedicamento,
            LocalTime horaProgramada,
            String diasSemana,
            boolean activo) {
        this.tratamientoMedicamento = tratamientoMedicamento;
        this.horaProgramada = horaProgramada;
        this.diasSemana = diasSemana;
        this.activo = activo;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public TratamientoMedicamento getTratamientoMedicamento() {
        return tratamientoMedicamento;
    }

    public void setTratamientoMedicamento(
            TratamientoMedicamento tratamientoMedicamento) {
        this.tratamientoMedicamento = tratamientoMedicamento;
    }

    public LocalTime getHoraProgramada() {
        return horaProgramada;
    }

    public void setHoraProgramada(LocalTime horaProgramada) {
        this.horaProgramada = horaProgramada;
    }

    public String getDiasSemana() {
        return diasSemana;
    }

    public void setDiasSemana(String diasSemana) {
        this.diasSemana = diasSemana;
    }

    public boolean isActivo() {
        return activo;
    }

    public void setActivo(boolean activo) {
        this.activo = activo;
    }
}