package cl.medcontrol.backend.service;

import java.util.List;
import java.util.Optional;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import cl.medcontrol.backend.model.Paciente;
import cl.medcontrol.backend.model.Tratamiento;
import cl.medcontrol.backend.model.Usuario;
import cl.medcontrol.backend.repository.PacienteRepository;
import cl.medcontrol.backend.repository.TratamientoRepository;
import cl.medcontrol.backend.repository.UsuarioRepository;

@Service
@Transactional
public class TratamientoService {

    private final TratamientoRepository tratamientoRepository;
    private final PacienteRepository pacienteRepository;
    private final UsuarioRepository usuarioRepository;

    public TratamientoService(
            TratamientoRepository tratamientoRepository,
            PacienteRepository pacienteRepository,
            UsuarioRepository usuarioRepository) {
        this.tratamientoRepository = tratamientoRepository;
        this.pacienteRepository = pacienteRepository;
        this.usuarioRepository = usuarioRepository;
    }

    @Transactional(readOnly = true)
    public List<Tratamiento> listarTodos() {
        return tratamientoRepository.findAll();
    }

    @Transactional(readOnly = true)
    public List<Tratamiento> listarPropios(String email) {
        Paciente paciente = obtenerPaciente(email);

        return tratamientoRepository.findByPacienteId(
            paciente.getId()
        );
    }

    @Transactional(readOnly = true)
    public Optional<Tratamiento> buscarPorId(Long id) {
        return tratamientoRepository.findById(id);
    }

    public Tratamiento guardar(String email, Tratamiento datos) {
        Paciente paciente = obtenerPaciente(email);

        validarDatos(datos);

        Tratamiento tratamiento = new Tratamiento(
            paciente,
            datos.getNombre().trim(),
            datos.getIndicaciones(),
            datos.getFechaInicio(),
            datos.getFechaFin(),
            datos.getEstado().trim()
        );

        validarFechas(tratamiento);

        return tratamientoRepository.save(tratamiento);
    }

    public Optional<Tratamiento> actualizarPropio(
            String email,
            Long id,
            Tratamiento datos) {

        Paciente paciente = obtenerPaciente(email);

        validarDatos(datos);

        return tratamientoRepository.findById(id)
            .map(tratamiento -> {

                if (!tratamiento.getPaciente().getId()
                        .equals(paciente.getId())) {
                    throw new ResponseStatusException(
                        HttpStatus.FORBIDDEN,
                        "No puedes modificar un tratamiento de otro paciente"
                    );
                }

                tratamiento.setNombre(datos.getNombre().trim());
                tratamiento.setIndicaciones(datos.getIndicaciones());
                tratamiento.setFechaInicio(datos.getFechaInicio());
                tratamiento.setFechaFin(datos.getFechaFin());
                tratamiento.setEstado(datos.getEstado().trim());

                validarFechas(tratamiento);

                return tratamientoRepository.save(tratamiento);
            });
    }

    public boolean eliminar(Long id) {
        if (!tratamientoRepository.existsById(id)) {
            return false;
        }

        tratamientoRepository.deleteById(id);
        return true;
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

    private void validarDatos(Tratamiento datos) {
        if (datos == null
                || datos.getNombre() == null
                || datos.getNombre().isBlank()
                || datos.getFechaInicio() == null
                || datos.getEstado() == null
                || datos.getEstado().isBlank()) {
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "El nombre, la fecha de inicio y el estado son obligatorios"
            );
        }
    }

    private void validarFechas(Tratamiento tratamiento) {
        if (tratamiento.getFechaFin() != null
                && tratamiento.getFechaFin()
                    .isBefore(tratamiento.getFechaInicio())) {
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "La fecha de término no puede ser anterior a la fecha de inicio"
            );
        }
    }
}
