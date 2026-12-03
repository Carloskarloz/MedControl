package cl.medcontrol.backend.dto;

public class MedicamentoDisponibleResponse {

    private Long id;
    private String nombre;
    private String principioActivo;
    private String presentacion;
    private String concentracion;

    public MedicamentoDisponibleResponse() {
    }

    public MedicamentoDisponibleResponse(
            Long id,
            String nombre,
            String principioActivo,
            String presentacion,
            String concentracion) {

        this.id = id;
        this.nombre = nombre;
        this.principioActivo = principioActivo;
        this.presentacion = presentacion;
        this.concentracion = concentracion;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getNombre() {
        return nombre;
    }

    public void setNombre(String nombre) {
        this.nombre = nombre;
    }

    public String getPrincipioActivo() {
        return principioActivo;
    }

    public void setPrincipioActivo(String principioActivo) {
        this.principioActivo = principioActivo;
    }

    public String getPresentacion() {
        return presentacion;
    }

    public void setPresentacion(String presentacion) {
        this.presentacion = presentacion;
    }

    public String getConcentracion() {
        return concentracion;
    }

    public void setConcentracion(String concentracion) {
        this.concentracion = concentracion;
    }
}
