package cl.medcontrol.backend.controller;

import cl.medcontrol.backend.dto.LoginRequest;
import cl.medcontrol.backend.dto.LoginResponse;
import cl.medcontrol.backend.model.Usuario;
import cl.medcontrol.backend.repository.UsuarioRepository;
import cl.medcontrol.backend.service.JwtService;

import jakarta.validation.Valid;
import org.springframework.transaction.annotation.Transactional;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;
    private final UsuarioRepository usuarioRepository;

    public AuthController(
            AuthenticationManager authenticationManager,
            JwtService jwtService,
            UsuarioRepository usuarioRepository) {
        this.authenticationManager = authenticationManager;
        this.jwtService = jwtService;
        this.usuarioRepository = usuarioRepository;
    }

    @Transactional(readOnly = true)
    @PostMapping("/login")
    public ResponseEntity<?> login(@Valid @RequestBody LoginRequest request) {

        try {
            Authentication authentication =
                    authenticationManager.authenticate(
                            new UsernamePasswordAuthenticationToken(
                                    request.getEmail(),
                                    request.getPassword()));

            UserDetails userDetails =
                    (UserDetails) authentication.getPrincipal();

            Usuario usuario = usuarioRepository.findByEmail(
                    userDetails.getUsername()).orElseThrow();

            String token = jwtService.generarToken(userDetails);

            LoginResponse response = new LoginResponse();
            response.setToken(token);
            response.setTipo("Bearer");
            response.setEmail(usuario.getEmail());
            response.setRol(usuario.getRol());
            response.setNombre(usuario.getNombre());

            if ("FARMACIA".equals(usuario.getRol())
                    && usuario.getInstitucion() != null) {
                response.setInstitucionId(
                        usuario.getInstitucion().getId());
                response.setInstitucionNombre(
                        usuario.getInstitucion().getNombre());
            }

            return ResponseEntity.ok(response);

        } catch (AuthenticationException e) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body("Correo o contraseña incorrectos, o usuario inactivo.");
        }
    }
}
