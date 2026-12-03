package cl.medcontrol.backend.service;

import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import cl.medcontrol.backend.model.Usuario;
import cl.medcontrol.backend.repository.UsuarioRepository;

@Service
public class CustomUserDetailsService implements UserDetailsService {

    private final UsuarioRepository usuarioRepository;

    public CustomUserDetailsService(
            UsuarioRepository usuarioRepository) {
        this.usuarioRepository = usuarioRepository;
    }

    @Override
    @Transactional(readOnly = true)
    public UserDetails loadUserByUsername(String email)
            throws UsernameNotFoundException {

        Usuario usuario = usuarioRepository.findByEmail(email)
                .orElseThrow(() -> new UsernameNotFoundException(
                        "No existe un usuario con ese correo"));

        boolean esFarmacia =
                "FARMACIA".equalsIgnoreCase(usuario.getRol());

        boolean institucionInactiva =
                esFarmacia
                && (usuario.getInstitucion() == null
                    || !usuario.getInstitucion().isActivo());

        boolean accesoDeshabilitado =
                !usuario.isActivo() || institucionInactiva;

        return User.withUsername(usuario.getEmail())
                .password(usuario.getPassword())
                .roles(usuario.getRol())
                .disabled(accesoDeshabilitado)
                .build();
    }
}