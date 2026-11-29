package cl.medcontrol.backend.service;

import java.util.List;
import java.util.Optional;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import cl.medcontrol.backend.model.Paciente;
import cl.medcontrol.backend.model.Usuario;
import cl.medcontrol.backend.repository.PacienteRepository;
import cl.medcontrol.backend.repository.UsuarioRepository;

@Service
@Transactional
public class PacienteService {

    private final PacienteRepository pacienteRepository;
    private final UsuarioRepository usuarioRepository;

    public PacienteService(
            PacienteRepository pacienteRepository,
            UsuarioRepository usuarioRepository) {
        this.pacienteRepository = pacienteRepository;
        this.usuarioRepository = usuarioRepository;
    }

    @Transactional(readOnly = true)
    public List<Paciente> listarTodos() {
        return pacienteRepository.findAll();
    }

    @Transactional(readOnly = true)
    public Optional<Paciente> buscarPorId(Long id) {
        return pacienteRepository.findById(id);
    }

    @Transactional(readOnly = true)
    public Optional<Paciente> buscarPorCorreo(String email) {
        Usuario usuario = obtenerUsuario(email);

        if (!"PACIENTE".equals(usuario.getRol())) {
            throw new ResponseStatusException(
                HttpStatus.FORBIDDEN,
                "El usuario no tiene rol de paciente"
            );
        }

        return pacienteRepository.findByUsuarioId(usuario.getId());
    }

    public Paciente guardar(String email, Paciente datos) {

        Usuario usuario = obtenerUsuario(email);

        if (!"PACIENTE".equals(usuario.getRol())) {
            throw new ResponseStatusException(
                HttpStatus.FORBIDDEN,
                "Solo los usuarios PACIENTE pueden crear su ficha"
            );
        }

        if (pacienteRepository.existsByUsuarioId(usuario.getId())) {
            throw new ResponseStatusException(
                HttpStatus.CONFLICT,
                "El usuario ya tiene una ficha de paciente"
            );
        }

        Paciente paciente = new Paciente(
            usuario,
            datos.getFechaNacimiento(),
            datos.getTelefono(),
            datos.getAlergias()
        );

        return pacienteRepository.save(paciente);
    }

    public Optional<Paciente> actualizarPropio(
            String email,
            Paciente datos) {

        Usuario usuario = obtenerUsuario(email);

        if (!"PACIENTE".equals(usuario.getRol())) {
            throw new ResponseStatusException(
                HttpStatus.FORBIDDEN,
                "El usuario no tiene rol de paciente"
            );
        }

        return pacienteRepository.findByUsuarioId(usuario.getId())
            .map(paciente -> {
                paciente.setFechaNacimiento(
                    datos.getFechaNacimiento()
                );

                paciente.setTelefono(
                    datos.getTelefono()
                );

                if (datos.getAlergias() != null) {
                    paciente.setAlergias(
                        datos.getAlergias()
                    );
                }

                return pacienteRepository.save(paciente);
            });
    }

    public boolean eliminar(Long id) {

        if (!pacienteRepository.existsById(id)) {
            return false;
        }

        pacienteRepository.deleteById(id);
        return true;
    }

    private Usuario obtenerUsuario(String email) {
        return usuarioRepository.findByEmail(email)
            .orElseThrow(() -> new ResponseStatusException(
                HttpStatus.NOT_FOUND,
                "No se encontró el usuario autenticado"
            ));
    }
}
