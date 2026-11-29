
package cl.medcontrol.backend.model;

import java.math.BigDecimal;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

@Entity
@Table(name = "tratamiento_medicamentos")
public class TratamientoMedicamento {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotNull(message = "El tratamiento es obligatorio")
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "tratamiento_id", nullable = false)
    private Tratamiento tratamiento;

    @NotNull(message = "El medicamento es obligatorio")
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "medicamento_id", nullable = false)
    private Medicamento medicamento;

    @NotNull(message = "La dosis es obligatoria")
    @DecimalMin(value = "0.0", inclusive = false,
            message = "La dosis debe ser mayor que cero")
    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal dosis;

    @NotBlank(message = "La unidad de dosis es obligatoria")
    @Size(max = 30)
    @Column(name = "unidad_dosis", nullable = false, length = 30)
    private String unidadDosis;

    @NotBlank(message = "La frecuencia es obligatoria")
    @Size(max = 100)
    @Column(nullable = false, length = 100)
    private String frecuencia;

    @Column(columnDefinition = "TEXT")
    private String instrucciones;

    public TratamientoMedicamento() {
    }

    public TratamientoMedicamento(
            Tratamiento tratamiento,
            Medicamento medicamento,
            BigDecimal dosis,
            String unidadDosis,
            String frecuencia,
            String instrucciones) {
        this.tratamiento = tratamiento;
        this.medicamento = medicamento;
        this.dosis = dosis;
        this.unidadDosis = unidadDosis;
        this.frecuencia = frecuencia;
        this.instrucciones = instrucciones;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Tratamiento getTratamiento() {
        return tratamiento;
    }

    public void setTratamiento(Tratamiento tratamiento) {
        this.tratamiento = tratamiento;
    }

    public Medicamento getMedicamento() {
        return medicamento;
    }

    public void setMedicamento(Medicamento medicamento) {
        this.medicamento = medicamento;
    }

    public BigDecimal getDosis() {
        return dosis;
    }

    public void setDosis(BigDecimal dosis) {
        this.dosis = dosis;
    }

    public String getUnidadDosis() {
        return unidadDosis;
    }

    public void setUnidadDosis(String unidadDosis) {
        this.unidadDosis = unidadDosis;
    }

    public String getFrecuencia() {
        return frecuencia;
    }

    public void setFrecuencia(String frecuencia) {
        this.frecuencia = frecuencia;
    }

    public String getInstrucciones() {
        return instrucciones;
    }

    public void setInstrucciones(String instrucciones) {
        this.instrucciones = instrucciones;
    }
}