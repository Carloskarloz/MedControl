package cl.medcontrol.backend.service;

import java.util.List;
import java.util.Optional;

import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import cl.medcontrol.backend.model.Institucion;
import cl.medcontrol.backend.repository.InstitucionRepository;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import cl.medcontrol.backend.exception.RecursoDuplicadoException;
import cl.medcontrol.backend.model.Usuario;
import cl.medcontrol.backend.repository.UsuarioRepository;

@Service
@Transactional
public class UsuarioService {

    private final UsuarioRepository usuarioRepository;
    private final PasswordEncoder passwordEncoder;
    private final InstitucionRepository institucionRepository;

    public UsuarioService(
            UsuarioRepository usuarioRepository,
            PasswordEncoder passwordEncoder,
            InstitucionRepository institucionRepository) {
        this.usuarioRepository = usuarioRepository;
        this.passwordEncoder = passwordEncoder;
        this.institucionRepository = institucionRepository;
    }

    @Transactional(readOnly = true)
    public List<Usuario> listarTodos() {
        return usuarioRepository.findAll();
    }

    @Transactional(readOnly = true)
    public Optional<Usuario> buscarPorId(Long id) {
        return usuarioRepository.findById(id);
    }

    @Transactional(readOnly = true)
    public Optional<Usuario> buscarPorEmail(String email) {
        return usuarioRepository.findByEmail(email);
    }

    public Usuario guardar(Usuario usuario) {

        if (usuarioRepository.existsByEmail(usuario.getEmail())) {
            throw new RecursoDuplicadoException(
                    "Ya existe un usuario registrado con ese email"
            );
        }

        if (usuario.getRut() != null
                && !usuario.getRut().isBlank()
                && usuarioRepository.existsByRut(usuario.getRut())) {

            throw new RecursoDuplicadoException(
                    "El RUT ya se encuentra registrado"
            );
        }

        // Todo registro público se crea como PACIENTE y activo.
        usuario.setRol("PACIENTE");
        usuario.setActivo(true);

        // La contraseña se almacena utilizando BCrypt.
        usuario.setPassword(
                passwordEncoder.encode(usuario.getPassword())
        );

        return usuarioRepository.save(usuario);
    }

    public Optional<Usuario> actualizar(
            Long id,
            Usuario datosActualizados) {

        return usuarioRepository.findById(id).map(usuario -> {

            if (!usuario.getEmail().equalsIgnoreCase(
                    datosActualizados.getEmail())
                    && usuarioRepository.existsByEmail(
                            datosActualizados.getEmail())) {

                throw new RecursoDuplicadoException(
                        "Ya existe un usuario registrado con ese email"
                );
            }

            usuario.setNombre(datosActualizados.getNombre());
            usuario.setEmail(datosActualizados.getEmail());

            // El rol no se modifica desde la actualización normal.
            usuario.setActivo(datosActualizados.isActivo());

            return usuarioRepository.save(usuario);
        });
    }

    public Optional<Usuario> cambiarEstado(
            Long id,
            boolean activo) {

        return usuarioRepository.findById(id).map(usuario -> {
            usuario.setActivo(activo);
            return usuarioRepository.save(usuario);
        });
    }

    public boolean eliminar(Long id) {

        if (!usuarioRepository.existsById(id)) {
            return false;
        }

        usuarioRepository.deleteById(id);
        return true;
    }

    public void asignarInstitucion(Long usuarioId, Long institucionId) {

        Usuario usuario = usuarioRepository.findById(usuarioId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Usuario no encontrado"));

        if (!"FARMACIA".equals(usuario.getRol())) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Solo se pueden asignar usuarios FARMACIA");
        }

        if (institucionId == null) {
            usuario.setInstitucion(null);
        } else {
            Institucion institucion = institucionRepository
                    .findById(institucionId)
                    .orElseThrow(() -> new ResponseStatusException(
                            HttpStatus.NOT_FOUND,
                            "Institucion no encontrada"));

            if (!institucion.isActivo()
                    || !"FARMACIA".equalsIgnoreCase(institucion.getTipo())) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "La institucion debe ser una farmacia activa");
            }

            usuario.setInstitucion(institucion);
        }

        usuarioRepository.save(usuario);
    }

}