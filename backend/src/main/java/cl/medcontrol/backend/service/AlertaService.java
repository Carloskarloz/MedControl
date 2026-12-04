package cl.medcontrol.backend.service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import cl.medcontrol.backend.model.Alerta;
import cl.medcontrol.backend.model.Institucion;
import cl.medcontrol.backend.model.LoteMedicamento;
import cl.medcontrol.backend.model.RegistroDosis;
import cl.medcontrol.backend.model.Usuario;
import cl.medcontrol.backend.repository.AlertaRepository;
import cl.medcontrol.backend.repository.InstitucionRepository;
import cl.medcontrol.backend.repository.LoteMedicamentoRepository;
import cl.medcontrol.backend.repository.RegistroDosisRepository;
import cl.medcontrol.backend.repository.UsuarioRepository;

@Service
@Transactional
public class AlertaService {

    private static final String TIPO_DOSIS_ATRASADA =
            "DOSIS_ATRASADA";

    private static final String TIPO_STOCK_BAJO =
            "STOCK_BAJO";

    private static final String TIPO_PROXIMO_VENCIMIENTO =
            "PROXIMO_VENCIMIENTO";

    private static final String TIPO_LOTE_VENCIDO =
            "LOTE_VENCIDO";

    private static final int UMBRAL_STOCK_BAJO = 10;

    private static final int DIAS_PROXIMO_VENCIMIENTO = 30;

    private static final ZoneId ZONA_CHILE =
            ZoneId.of("America/Santiago");

    private final AlertaRepository alertaRepository;
    private final RegistroDosisRepository registroDosisRepository;
    private final UsuarioRepository usuarioRepository;
    private final InstitucionRepository institucionRepository;
    private final LoteMedicamentoRepository loteMedicamentoRepository;

    public AlertaService(
            AlertaRepository alertaRepository,
            RegistroDosisRepository registroDosisRepository,
            UsuarioRepository usuarioRepository,
            InstitucionRepository institucionRepository,
            LoteMedicamentoRepository loteMedicamentoRepository) {

        this.alertaRepository = alertaRepository;
        this.registroDosisRepository = registroDosisRepository;
        this.usuarioRepository = usuarioRepository;
        this.institucionRepository = institucionRepository;
        this.loteMedicamentoRepository = loteMedicamentoRepository;
    }

    // =====================================================
    // ALERTAS DE DOSIS PARA PACIENTES
    // =====================================================

    public int generarAlertasDosisAtrasadas() {

        LocalDateTime ahora = LocalDateTime.now(ZONA_CHILE);

        List<RegistroDosis> dosisAtrasadas =
                registroDosisRepository
                        .findByEstadoAndFechaHoraProgramadaBefore(
                                "PENDIENTE",
                                ahora
                        );

        int alertasGeneradas = 0;

        for (RegistroDosis registro : dosisAtrasadas) {

            Usuario usuario = registro
                    .getHorarioDosis()
                    .getTratamientoMedicamento()
                    .getTratamiento()
                    .getPaciente()
                    .getUsuario();

            if (usuario == null
                    || !usuario.isActivo()
                    || !"PACIENTE".equals(usuario.getRol())) {
                continue;
            }

            boolean alertaExiste =
                    alertaRepository.existsByRegistroDosisIdAndTipo(
                            registro.getId(),
                            TIPO_DOSIS_ATRASADA
                    );

            if (alertaExiste) {
                continue;
            }

            String mensaje = "Tienes una dosis atrasada programada para "
                    + registro.getFechaHoraProgramada()
                            .toLocalDate()
                    + " a las "
                    + registro.getFechaHoraProgramada()
                            .toLocalTime()
                    + ". Revisa tu tratamiento.";

            Alerta alerta = new Alerta(
                    usuario,
                    registro,
                    TIPO_DOSIS_ATRASADA,
                    mensaje
            );

            alertaRepository.save(alerta);
            alertasGeneradas++;
        }

        return alertasGeneradas;
    }

    // =====================================================
    // ALERTAS DE INVENTARIO PARA FARMACIAS
    // =====================================================

    public int generarAlertasInventario() {

        LocalDate hoy = LocalDate.now(ZONA_CHILE);

        LocalDate fechaLimite =
                hoy.plusDays(DIAS_PROXIMO_VENCIMIENTO);

        List<Institucion> instituciones =
                institucionRepository.findByActivoTrue();

        int alertasGeneradas = 0;

        for (Institucion institucion : instituciones) {

            Long institucionId = institucion.getId();

            List<LoteMedicamento> lotesStockBajo =
                    loteMedicamentoRepository
                            .findByInstitucionIdAndCantidadDisponibleLessThanEqual(
                                    institucionId,
                                    UMBRAL_STOCK_BAJO
                            );

            alertasGeneradas += generarAlertasPorLotes(
                    lotesStockBajo,
                    TIPO_STOCK_BAJO
            );

            List<LoteMedicamento> lotesProximosAVencer =
                    loteMedicamentoRepository
                            .findByInstitucionIdAndFechaVencimientoBetween(
                                    institucionId,
                                    hoy,
                                    fechaLimite
                            );

            alertasGeneradas += generarAlertasPorLotes(
                    lotesProximosAVencer,
                    TIPO_PROXIMO_VENCIMIENTO
            );

            List<LoteMedicamento> lotesVencidos =
                    loteMedicamentoRepository
                            .findByInstitucionIdAndFechaVencimientoBefore(
                                    institucionId,
                                    hoy
                            );

            alertasGeneradas += generarAlertasPorLotes(
                    lotesVencidos,
                    TIPO_LOTE_VENCIDO
            );
        }

        return alertasGeneradas;
    }

    private int generarAlertasPorLotes(
            List<LoteMedicamento> lotes,
            String tipo) {

        int alertasGeneradas = 0;

        for (LoteMedicamento lote : lotes) {

            if (lote.getInstitucion() == null
                    || lote.getMedicamento() == null) {
                continue;
            }

            Long institucionId = lote.getInstitucion().getId();

            List<Usuario> usuariosFarmacia =
                    usuarioRepository
                            .findByInstitucionIdAndRolAndActivoTrue(
                                    institucionId,
                                    "FARMACIA"
                            );

            for (Usuario usuario : usuariosFarmacia) {

                boolean alertaExiste =
                        alertaRepository
                                .existsByLoteMedicamentoIdAndTipoAndUsuarioId(
                                        lote.getId(),
                                        tipo,
                                        usuario.getId()
                                );

                if (alertaExiste) {
                    continue;
                }

                String mensaje = construirMensajeInventario(
                        lote,
                        tipo
                );

                Alerta alerta = new Alerta(
                        usuario,
                        lote,
                        tipo,
                        mensaje
                );

                alertaRepository.save(alerta);
                alertasGeneradas++;
            }
        }

        return alertasGeneradas;
    }

    private String construirMensajeInventario(
            LoteMedicamento lote,
            String tipo) {

        String nombreMedicamento =
                lote.getMedicamento().getNombre();

        String codigoLote = lote.getCodigoLote();

        if (TIPO_STOCK_BAJO.equals(tipo)) {

            return "Stock bajo: el medicamento "
                    + nombreMedicamento
                    + ", lote "
                    + codigoLote
                    + ", tiene solamente "
                    + lote.getCantidadDisponible()
                    + " unidades disponibles.";
        }

        if (TIPO_PROXIMO_VENCIMIENTO.equals(tipo)) {

            return "Próximo vencimiento: el medicamento "
                    + nombreMedicamento
                    + ", lote "
                    + codigoLote
                    + ", vence el "
                    + lote.getFechaVencimiento()
                    + ".";
        }

        if (TIPO_LOTE_VENCIDO.equals(tipo)) {

            return "Lote vencido: el medicamento "
                    + nombreMedicamento
                    + ", lote "
                    + codigoLote
                    + ", venció el "
                    + lote.getFechaVencimiento()
                    + ".";
        }

        return "Se ha generado una alerta para el lote "
                + codigoLote
                + " del medicamento "
                + nombreMedicamento
                + ".";
    }

    // =====================================================
    // CONSULTAS DE ALERTAS PARA PACIENTES
    // =====================================================

    @Transactional(readOnly = true)
    public List<Alerta> listarAlertas(String email) {

        Usuario usuario = obtenerPaciente(email);

        return alertaRepository
                .findByUsuarioIdOrderByFechaCreacionDesc(
                        usuario.getId()
                );
    }

    @Transactional(readOnly = true)
    public List<Alerta> listarNoLeidas(String email) {

        Usuario usuario = obtenerPaciente(email);

        return alertaRepository
                .findByUsuarioIdAndLeidaFalse(
                        usuario.getId()
                );
    }

    @Transactional(readOnly = true)
    public long contarNoLeidas(String email) {

        Usuario usuario = obtenerPaciente(email);

        return alertaRepository
                .countByUsuarioIdAndLeidaFalse(
                        usuario.getId()
                );
    }

    public Alerta marcarComoLeida(
            String email,
            Long alertaId) {

        Usuario usuario = obtenerPaciente(email);

        Alerta alerta = alertaRepository
                .findByIdAndUsuarioId(
                        alertaId,
                        usuario.getId()
                )
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "No se encontró la alerta"
                ));

        alerta.setLeida(true);

        return alertaRepository.save(alerta);
    }

    // =====================================================
    // CONSULTAS DE ALERTAS PARA FARMACIAS
    // =====================================================

    @Transactional(readOnly = true)
    public List<Alerta> listarAlertasFarmacia(String email) {

        Usuario usuario = obtenerUsuarioFarmacia(email);

        return alertaRepository
                .findByUsuarioIdAndLoteMedicamentoInstitucionIdOrderByFechaCreacionDesc(
                        usuario.getId(), usuario.getInstitucion().getId()
                );
    }

    @Transactional(readOnly = true)
    public List<Alerta> listarNoLeidasFarmacia(String email) {

        Usuario usuario = obtenerUsuarioFarmacia(email);

        return alertaRepository
                .findByUsuarioIdAndLoteMedicamentoInstitucionIdAndLeidaFalse(
                        usuario.getId(), usuario.getInstitucion().getId()
                );
    }

    @Transactional(readOnly = true)
    public long contarNoLeidasFarmacia(String email) {

        Usuario usuario = obtenerUsuarioFarmacia(email);

        return alertaRepository
                .countByUsuarioIdAndLoteMedicamentoInstitucionIdAndLeidaFalse(
                        usuario.getId(), usuario.getInstitucion().getId()
                );
    }

    public Alerta marcarComoLeidaFarmacia(
            String email,
            Long alertaId) {

        Usuario usuario = obtenerUsuarioFarmacia(email);

        Alerta alerta = alertaRepository
                .findByIdAndUsuarioIdAndLoteMedicamentoInstitucionId(
                        alertaId,
                        usuario.getId(), usuario.getInstitucion().getId()
                )
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "No se encontró la alerta"
                ));

        alerta.setLeida(true);

        return alertaRepository.save(alerta);
    }

    // =====================================================
    // VALIDACIONES DE USUARIOS
    // =====================================================

    private Usuario obtenerPaciente(String email) {

        Usuario usuario = usuarioRepository.findByEmail(email)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "No se encontró el usuario autenticado"
                ));

        if (!usuario.isActivo()) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "El usuario se encuentra inactivo"
            );
        }

        if (!"PACIENTE".equals(usuario.getRol())) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Esta operación está disponible solamente para pacientes"
            );
        }

        return usuario;
    }

    private Usuario obtenerUsuarioFarmacia(String email) {

        Usuario usuario = usuarioRepository.findByEmail(email)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "No se encontró el usuario autenticado"
                ));

        if (!usuario.isActivo()) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "El usuario se encuentra inactivo"
            );
        }

        if (!"FARMACIA".equals(usuario.getRol())) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Esta operación está disponible solamente para farmacias"
            );
        }

        if (usuario.getInstitucion() == null
                || !usuario.getInstitucion().isActivo()) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "El usuario no pertenece a una institución activa"
            );
        }

        return usuario;
    }
}
