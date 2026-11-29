
package cl.medcontrol.backend.service;

import java.util.List;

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
    private final TratamientoMedicamentoRepository tratamientoMedicamentoRepository;
    private final UsuarioRepository usuarioRepository;
    private final PacienteRepository pacienteRepository;

    public HorarioDosisService(
            HorarioDosisRepository horarioRepository,
            TratamientoMedicamentoRepository tratamientoMedicamentoRepository,
            UsuarioRepository usuarioRepository,
            PacienteRepository pacienteRepository) {

        this.horarioRepository = horarioRepository;
        this.tratamientoMedicamentoRepository = tratamientoMedicamentoRepository;
        this.usuarioRepository = usuarioRepository;
        this.pacienteRepository = pacienteRepository;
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

        if (datos.getDiasSemana().trim().length() > 30) {
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Los días de la semana no pueden superar los 30 caracteres"
            );
        }
    }
}
