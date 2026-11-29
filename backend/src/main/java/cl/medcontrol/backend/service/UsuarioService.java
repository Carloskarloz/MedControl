package cl.medcontrol.backend.service;

import java.util.List;
import java.util.Optional;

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

    public UsuarioService(
            UsuarioRepository usuarioRepository,
            PasswordEncoder passwordEncoder) {
        this.usuarioRepository = usuarioRepository;
        this.passwordEncoder = passwordEncoder;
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
}