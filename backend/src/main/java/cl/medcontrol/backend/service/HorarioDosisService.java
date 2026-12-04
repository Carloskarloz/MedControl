package cl.medcontrol.backend.service;

import java.util.List;
import java.util.Locale;
import java.util.Set;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import cl.medcontrol.backend.model.HorarioDosis;
import cl.medcontrol.backend.model.Paciente;
import cl.medcontrol.backend.model.TratamientoMedicamento;
import cl.medcontrol.backend.model.Usuario;
import cl.medcontrol.backend.repository.HorarioDosisRepository;
import cl.medcontrol.backend.repository.PacienteRepository;
import cl.medcontrol.backend.repository.TratamientoMedicamentoRepository;
import cl.medcontrol.backend.repository.UsuarioRepository;

@Service
@Transactional
public class HorarioDosisService {

    private final HorarioDosisRepository horarioRepository;
    private final cl.medcontrol.backend.repository.RegistroDosisRepository registroRepository;
    private final TratamientoMedicamentoRepository tratamientoMedicamentoRepository;
    private final UsuarioRepository usuarioRepository;
    private final PacienteRepository pacienteRepository;

    public HorarioDosisService(
            HorarioDosisRepository horarioRepository,
            TratamientoMedicamentoRepository tratamientoMedicamentoRepository,
            UsuarioRepository usuarioRepository,
            PacienteRepository pacienteRepository,
            cl.medcontrol.backend.repository.RegistroDosisRepository registroRepository) {

        this.horarioRepository = horarioRepository;
        this.tratamientoMedicamentoRepository = tratamientoMedicamentoRepository;
        this.usuarioRepository = usuarioRepository;
        this.pacienteRepository = pacienteRepository;
        this.registroRepository = registroRepository;
    }

    @Transactional(readOnly = true)
    public List<HorarioDosis> listarPorTratamientoMedicamento(
            String email,
            Long tratamientoMedicamentoId) {

        obtenerTratamientoMedicamentoPropio(
            email,
            tratamientoMedicamentoId
        );

        return horarioRepository
            .findByTratamientoMedicamentoIdAndActivoTrue(
                tratamientoMedicamentoId
            );
    }

    public HorarioDosis crear(
            String email,
            Long tratamientoMedicamentoId,
            HorarioDosis datos) {

        TratamientoMedicamento tratamientoMedicamento =
            obtenerTratamientoMedicamentoPropio(
                email,
                tratamientoMedicamentoId
            );

        validarDatos(datos);
        validarSinDuplicados(tratamientoMedicamentoId, datos, null);

        HorarioDosis horario = new HorarioDosis(
            tratamientoMedicamento,
            datos.getHoraProgramada(),
            datos.getDiasSemana().trim(),
            true
        );

        return horarioRepository.save(horario);
    }

    public HorarioDosis actualizar(
            String email,
            Long id,
            HorarioDosis datos) {

        HorarioDosis horario = obtenerHorarioPropio(email, id);

        validarDatos(datos);
        validarSinDuplicados(
            horario.getTratamientoMedicamento().getId(),
            datos,
            id
        );

        horario.setHoraProgramada(datos.getHoraProgramada());
        horario.setDiasSemana(datos.getDiasSemana().trim());

        return horarioRepository.save(horario);
    }

    public void desactivar(String email, Long id) {

        HorarioDosis horario = obtenerHorarioPropio(email, id);

        horario.setActivo(false);

        horarioRepository.save(horario);
    }

    private HorarioDosis obtenerHorarioPropio(
            String email,
            Long id) {

        HorarioDosis horario = horarioRepository.findById(id)
            .orElseThrow(() -> new ResponseStatusException(
                HttpStatus.NOT_FOUND,
                "No se encontró el horario solicitado"
            ));

        obtenerTratamientoMedicamentoPropio(
            email,
            horario.getTratamientoMedicamento().getId()
        );

        return horario;
    }

    private TratamientoMedicamento obtenerTratamientoMedicamentoPropio(
            String email,
            Long id) {

        Paciente paciente = obtenerPaciente(email);

        TratamientoMedicamento tratamientoMedicamento =
            tratamientoMedicamentoRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "No se encontró el medicamento asociado al tratamiento"
                ));

        if (!tratamientoMedicamento.getTratamiento()
                .getPaciente().getId().equals(paciente.getId())) {

            throw new ResponseStatusException(
                HttpStatus.FORBIDDEN,
                "No puedes acceder a horarios de otro paciente"
            );
        }

        return tratamientoMedicamento;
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

    private void validarSinDuplicados(
            Long tratamientoMedicamentoId,
            HorarioDosis datos,
            Long horarioIdExcluir) {

        List<HorarioDosis> existentes =
            horarioRepository.findByTratamientoMedicamentoIdAndActivoTrue(
                tratamientoMedicamentoId
            );

        for (HorarioDosis existente : existentes) {

            if (horarioIdExcluir != null
                    && horarioIdExcluir.equals(existente.getId())) {
                continue;
            }

            if (datos.getHoraProgramada().equals(
                    existente.getHoraProgramada())
                    && compartenDias(
                        datos.getDiasSemana(),
                        existente.getDiasSemana()
                    )) {

                throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Ya existe un horario activo para ese medicamento con la misma hora y días coincidentes"
                );
            }
        }
    }

    private boolean compartenDias(String diasA, String diasB) {

        String configuracionA = diasA.trim().toUpperCase(Locale.ROOT);
        String configuracionB = diasB.trim().toUpperCase(Locale.ROOT);

        if ("TODOS".equals(configuracionA)
                || "TODOS".equals(configuracionB)) {
            return true;
        }

        String[] listaA = configuracionA.split(",");
        String[] listaB = configuracionB.split(",");

        for (String diaA : listaA) {
            for (String diaB : listaB) {

                if (diaA.trim().equals(diaB.trim())) {
                    return true;
                }
            }
        }

        return false;
    }

    private void validarDatos(HorarioDosis datos) {

        if (datos == null
                || datos.getHoraProgramada() == null
                || datos.getDiasSemana() == null
                || datos.getDiasSemana().isBlank()) {

            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "La hora programada y los días de la semana son obligatorios"
            );
        }

        String configuracion = datos.getDiasSemana()
            .trim()
            .toUpperCase(Locale.ROOT);

        if (configuracion.length() > 30) {
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Los días de la semana no pueden superar los 30 caracteres"
            );
        }

        if (!"TODOS".equals(configuracion)) {

            Set<String> diasValidos = Set.of(
                "LUN", "MAR", "MIE", "JUE", "VIE", "SAB", "DOM"
            );

            String[] dias = configuracion.split(",", -1);

            for (int i = 0; i < dias.length; i++) {

                dias[i] = dias[i].trim();

                if (!diasValidos.contains(dias[i])) {
                    throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Configuración de días no válida. Usa LUN,MAR,MIE,JUE,VIE,SAB,DOM o TODOS"
                    );
                }
            }

            configuracion = String.join(",", dias);
        }

        datos.setDiasSemana(configuracion);
    }

    public void finalizarSeguimiento(String email, Long id) {
        obtenerTratamientoMedicamentoPropio(email, id);

        var horarios = horarioRepository
            .findByTratamientoMedicamentoIdAndActivoTrue(id);

        for (HorarioDosis horario : horarios) {
            horario.setActivo(false);
            horarioRepository.save(horario);

            var registros = registroRepository
                .findByHorarioDosisId(horario.getId());

            for (var registro : registros) {
                if ("PENDIENTE".equals(registro.getEstado())) {
                    registro.setEstado("CANCELADA");
                    registroRepository.save(registro);
                }
            }
        }
    }
}