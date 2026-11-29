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
@Table(name = "alertas")
public class Alerta {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotNull(message = "El usuario destinatario es obligatorio")
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "usuario_id", nullable = false)
    private Usuario usuario;

    // Relación utilizada para las alertas de dosis de pacientes.
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "registro_dosis_id")
    private RegistroDosis registroDosis;

    // Relación utilizada para las alertas de inventario de farmacias.
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "lote_medicamento_id")
    private LoteMedicamento loteMedicamento;

    @NotBlank(message = "El tipo de alerta es obligatorio")
    @Size(max = 50)
    @Column(nullable = false, length = 50)
    private String tipo;

    @NotBlank(message = "El mensaje de alerta es obligatorio")
    @Size(max = 500)
    @Column(nullable = false, length = 500)
    private String mensaje;

    @Column(
        name = "fecha_creacion",
        nullable = false,
        insertable = false,
        updatable = false
    )
    private LocalDateTime fechaCreacion;

    @Column(nullable = false)
    private boolean leida = false;

    public Alerta() {
    }

    // Constructor para alertas de dosis de pacientes.
    public Alerta(
            Usuario usuario,
            RegistroDosis registroDosis,
            String tipo,
            String mensaje) {

        this.usuario = usuario;
        this.registroDosis = registroDosis;
        this.tipo = tipo;
        this.mensaje = mensaje;
    }

    // Constructor para alertas de inventario de farmacias.
    public Alerta(
            Usuario usuario,
            LoteMedicamento loteMedicamento,
            String tipo,
            String mensaje) {

        this.usuario = usuario;
        this.loteMedicamento = loteMedicamento;
        this.tipo = tipo;
        this.mensaje = mensaje;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Usuario getUsuario() {
        return usuario;
    }

    public void setUsuario(Usuario usuario) {
        this.usuario = usuario;
    }

    public RegistroDosis getRegistroDosis() {
        return registroDosis;
    }

    public void setRegistroDosis(RegistroDosis registroDosis) {
        this.registroDosis = registroDosis;
    }

    public LoteMedicamento getLoteMedicamento() {
        return loteMedicamento;
    }

    public void setLoteMedicamento(LoteMedicamento loteMedicamento) {
        this.loteMedicamento = loteMedicamento;
    }

    public String getTipo() {
        return tipo;
    }

    public void setTipo(String tipo) {
        this.tipo = tipo;
    }

    public String getMensaje() {
        return mensaje;
    }

    public void setMensaje(String mensaje) {
        this.mensaje = mensaje;
    }

    public LocalDateTime getFechaCreacion() {
        return fechaCreacion;
    }

    public boolean isLeida() {
        return leida;
    }

    public void setLeida(boolean leida) {
        this.leida = leida;
    }
}
