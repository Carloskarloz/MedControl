package cl.medcontrol.backend.dto;

import java.time.LocalDate;

public class LoteMedicamentoResponse {

    private Long id;
    private Long institucionId;
    private String institucionNombre;
    private Long medicamentoId;
    private String medicamentoNombre;
    private String codigoLote;
    private Integer cantidadDisponible;
    private LocalDate fechaIngreso;
    private LocalDate fechaVencimiento;
    private String estado;

    public LoteMedicamentoResponse(
            Long id,
            Long institucionId,
            String institucionNombre,
            Long medicamentoId,
            String medicamentoNombre,
            String codigoLote,
            Integer cantidadDisponible,
            LocalDate fechaIngreso,
            LocalDate fechaVencimiento,
            String estado) {

        this.id = id;
        this.institucionId = institucionId;
        this.institucionNombre = institucionNombre;
        this.medicamentoId = medicamentoId;
        this.medicamentoNombre = medicamentoNombre;
        this.codigoLote = codigoLote;
        this.cantidadDisponible = cantidadDisponible;
        this.fechaIngreso = fechaIngreso;
        this.fechaVencimiento = fechaVencimiento;
        this.estado = estado;
    }

    public Long getId() {
        return id;
    }

    public Long getInstitucionId() {
        return institucionId;
    }

    public String getInstitucionNombre() {
        return institucionNombre;
    }

    public Long getMedicamentoId() {
        return medicamentoId;
    }

    public String getMedicamentoNombre() {
        return medicamentoNombre;
    }

    public String getCodigoLote() {
        return codigoLote;
    }

    public Integer getCantidadDisponible() {
        return cantidadDisponible;
    }

    public LocalDate getFechaIngreso() {
        return fechaIngreso;
    }

    public LocalDate getFechaVencimiento() {
        return fechaVencimiento;
    }

    public String getEstado() {
        return estado;
    }
}
