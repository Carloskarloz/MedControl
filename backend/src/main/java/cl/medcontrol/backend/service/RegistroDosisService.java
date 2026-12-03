package cl.medcontrol.backend.service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import cl.medcontrol.backend.model.HorarioDosis;
import cl.medcontrol.backend.model.Paciente;
import cl.medcontrol.backend.model.RegistroDosis;
import cl.medcontrol.backend.model.Usuario;
import cl.medcontrol.backend.repository.HorarioDosisRepository;
import cl.medcontrol.backend.repository.PacienteRepository;
import cl.medcontrol.backend.repository.RegistroDosisRepository;
import cl.medcontrol.backend.repository.UsuarioRepository;

@Service
@Transactional
public class RegistroDosisService {

    private final RegistroDosisRepository registroRepository;
    private final HorarioDosisRepository horarioRepository;
    private final UsuarioRepository usuarioRepository;
    private final PacienteRepository pacienteRepository;

    public RegistroDosisService(
            RegistroDosisRepository registroRepository,
            HorarioDosisRepository horarioRepository,
            UsuarioRepository usuarioRepository,
            PacienteRepository pacienteRepository) {

        this.registroRepository = registroRepository;
        this.horarioRepository = horarioRepository;
        this.usuarioRepository = usuarioRepository;
        this.pacienteRepository = pacienteRepository;
    }

    @Transactional(readOnly = true)
    public List<RegistroDosis> listarHistorial(String email) {

        Paciente paciente = obtenerPaciente(email);

        return registroRepository
            .findByHorarioDosis_TratamientoMedicamento_Tratamiento_Paciente_IdOrderByFechaHoraProgramadaDesc(
                paciente.getId()
            );
    }

    @Transactional(readOnly = true)
    public List<RegistroDosis> listarPendientes(String email) {

        Paciente paciente = obtenerPaciente(email);

        return registroRepository
            .findByHorarioDosis_TratamientoMedicamento_Tratamiento_Paciente_IdAndEstadoOrderByFechaHoraProgramadaAsc(
                paciente.getId(),
                "PENDIENTE"
            );
    }

    public RegistroDosis crearPendiente(
            String email,
            Long horarioDosisId,
            LocalDateTime fechaHoraProgramada) {

        HorarioDosis horario = obtenerHorarioPropio(
            email,
            horarioDosisId
        );

        if (!horario.isActivo()) {
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "No se pueden registrar dosis para un horario inactivo"
            );
        }

        if (fechaHoraProgramada == null) {
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "La fecha y hora programadas son obligatorias"
            );
        }

        var tratamiento = horario.getTratamientoMedicamento().getTratamiento();

        if (!"ACTIVO".equals(tratamiento.getEstado())) {
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "No se pueden registrar dosis para un tratamiento inactivo"
            );
        }

        LocalDate fechaDosis = fechaHoraProgramada.toLocalDate();

        if (tratamiento.getFechaInicio() == null
                || fechaDosis.isBefore(tratamiento.getFechaInicio())) {
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "La dosis no puede programarse antes del inicio del tratamiento"
            );
        }

        if (tratamiento.getFechaFin() != null
                && fechaDosis.isAfter(tratamiento.getFechaFin())) {
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "La dosis no puede programarse después del término del tratamiento"
            );
        }
        List<RegistroDosis> registros =
            registroRepository.findByHorarioDosisId(horarioDosisId);

        boolean existeRegistro = registros.stream()
            .anyMatch(registro ->
                registro.getFechaHoraProgramada()
                    .equals(fechaHoraProgramada)
            );

        if (existeRegistro) {
            throw new ResponseStatusException(
                HttpStatus.CONFLICT,
                "Ya existe un registro para esa fecha y horario"
            );
        }

        RegistroDosis registro = new RegistroDosis(
            horario,
            fechaHoraProgramada,
            null,
            "PENDIENTE"
        );

        return registroRepository.save(registro);
    }

    public RegistroDosis registrarTomada(
            String email,
            Long registroId) {

        RegistroDosis registro = obtenerRegistroPropio(
            email,
            registroId
        );

        validarPendiente(registro);
        validarFechaProgramada(registro);

        registro.setEstado("TOMADA");
        registro.setFechaHoraReal(LocalDateTime.now(ZoneId.of("America/Santiago")));

        return registroRepository.save(registro);
    }

    public RegistroDosis registrarOmitida(
            String email,
            Long registroId) {

        RegistroDosis registro = obtenerRegistroPropio(
            email,
            registroId
        );

        validarPendiente(registro);
        validarFechaProgramada(registro);

        registro.setEstado("OMITIDA");
        registro.setFechaHoraReal(null);

        return registroRepository.save(registro);
    }

    private RegistroDosis obtenerRegistroPropio(
            String email,
            Long registroId) {

        RegistroDosis registro = registroRepository.findById(registroId)
            .orElseThrow(() -> new ResponseStatusException(
                HttpStatus.NOT_FOUND,
                "No se encontró el registro de dosis"
            ));

        obtenerHorarioPropio(
            email,
            registro.getHorarioDosis().getId()
        );

        return registro;
    }

    private HorarioDosis obtenerHorarioPropio(
            String email,
            Long horarioDosisId) {

        Paciente paciente = obtenerPaciente(email);

        HorarioDosis horario = horarioRepository.findById(horarioDosisId)
            .orElseThrow(() -> new ResponseStatusException(
                HttpStatus.NOT_FOUND,
                "No se encontró el horario de dosis"
            ));

        if (!horario.getTratamientoMedicamento()
                .getTratamiento()
                .getPaciente()
                .getId()
                .equals(paciente.getId())) {

            throw new ResponseStatusException(
                HttpStatus.FORBIDDEN,
                "No puedes acceder a registros de otro paciente"
            );
        }

        return horario;
    }

    private Paciente obtenerPaciente(String email) {

        Usuario usuario = usuarioRepository.findByEmail(email)
            .orElseThrow(() -> new ResponseStatusException(
                HttpStatus.NOT_FOUND,
                "No se encontró el usuario autenticado"
            ));

        if (!"PACIENTE".equals(usuario.getRol())) {
            throw new ResponseStatusException(
                HttpStatus.FORBIDDEN,
                "Esta operación está disponible solamente para pacientes"
            );
        }

        return pacienteRepository.findByUsuarioId(usuario.getId())
            .orElseThrow(() -> new ResponseStatusException(
                HttpStatus.NOT_FOUND,
                "El usuario todavía no tiene una ficha de paciente"
            ));
    }

    // Solo se permite registrar dosis programadas para el día actual en Chile.
    private void validarFechaProgramada(RegistroDosis registro) {

        if (registro.getFechaHoraProgramada() == null) {
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "La dosis no tiene una fecha programada válida"
            );
        }

        LocalDate fechaProgramada =
            registro.getFechaHoraProgramada().toLocalDate();

        LocalDate hoy = LocalDate.now(
            ZoneId.of("America/Santiago")
        );

        if (!fechaProgramada.equals(hoy)) {
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Solo puedes registrar dosis programadas para el día de hoy"
            );
        }
    }
    private void validarPendiente(RegistroDosis registro) {

        if (!"PENDIENTE".equals(registro.getEstado())) {
            throw new ResponseStatusException(
                HttpStatus.CONFLICT,
                "Esta dosis ya fue registrada y no se puede modificar"
            );
        }
    }
}
