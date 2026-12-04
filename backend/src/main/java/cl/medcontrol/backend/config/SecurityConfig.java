package cl.medcontrol.backend.config;

import cl.medcontrol.backend.security.JwtAuthenticationFilter;

import jakarta.servlet.DispatcherType;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;
import java.util.List;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

@Configuration
@EnableWebSecurity
public class SecurityConfig {

    private final JwtAuthenticationFilter jwtAuthenticationFilter;

    public SecurityConfig(
            JwtAuthenticationFilter jwtAuthenticationFilter) {
        this.jwtAuthenticationFilter = jwtAuthenticationFilter;
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public AuthenticationManager authenticationManager(
            AuthenticationConfiguration configuration) throws Exception {
        return configuration.getAuthenticationManager();
    }

    @Bean
    public CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration configuration = new CorsConfiguration();

        configuration.setAllowedOrigins(List.of(
            "http://localhost:5500",
            "http://127.0.0.1:5500"
        ));

        configuration.setAllowedMethods(List.of(
            "GET", "POST", "PUT", "DELETE", "OPTIONS"
        ));

        configuration.setAllowedHeaders(List.of("*"));
        configuration.setAllowCredentials(true);
        configuration.setMaxAge(3600L);

        UrlBasedCorsConfigurationSource source =
            new UrlBasedCorsConfigurationSource();

        source.registerCorsConfiguration("/**", configuration);

        return source;
    }

    @Bean
    public SecurityFilterChain securityFilterChain(
            HttpSecurity http) throws Exception {

        http
            .cors(cors -> cors.configurationSource(corsConfigurationSource()))
            .csrf(csrf -> csrf.disable())
            .sessionManagement(session ->
                session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .httpBasic(basic -> basic.disable())
            .formLogin(form -> form.disable())

            .authorizeHttpRequests(auth -> auth

                .dispatcherTypeMatchers(DispatcherType.ERROR).permitAll()
                .requestMatchers(HttpMethod.OPTIONS, "/**").permitAll()

                // Login y registro públicos
                .requestMatchers(HttpMethod.POST, "/api/auth/login").permitAll()
                .requestMatchers(HttpMethod.POST, "/api/usuarios").permitAll()

                // Instituciones: acceso exclusivo para ADMIN
                .requestMatchers(
                    "/api/instituciones",
                    "/api/instituciones/**"
                ).hasRole("ADMIN")

                // Usuarios: ADMIN
                .requestMatchers("/api/usuarios", "/api/usuarios/**")
                    .hasRole("ADMIN")

                // Catálogo de medicamentos disponibles
                // PACIENTE, FARMACIA y ADMIN pueden consultar
                .requestMatchers(
                    HttpMethod.GET,
                    "/api/medicamentos/disponibles"
                ).hasAnyRole("PACIENTE", "FARMACIA", "ADMIN")

                // Resto de medicamentos: FARMACIA y ADMIN
                .requestMatchers("/api/medicamentos", "/api/medicamentos/**")
                    .hasAnyRole("FARMACIA", "ADMIN")

                // Inventario por lotes: FARMACIA y ADMIN
                .requestMatchers(
                    HttpMethod.GET,
                    "/api/lotes",
                    "/api/lotes/*"
                ).hasAnyRole("FARMACIA", "ADMIN")

                .requestMatchers(
                    HttpMethod.POST,
                    "/api/lotes"
                ).hasAnyRole("FARMACIA", "ADMIN")

                .requestMatchers(
                    HttpMethod.PUT,
                    "/api/lotes/*"
                ).hasAnyRole("FARMACIA", "ADMIN")

                .requestMatchers(
                    HttpMethod.DELETE,
                    "/api/lotes/*"
                ).hasAnyRole("FARMACIA", "ADMIN")

                // Bloquear otros métodos y rutas de lotes
                .requestMatchers("/api/lotes", "/api/lotes/**")
                    .denyAll()

                // Pacientes
                .requestMatchers(HttpMethod.GET, "/api/pacientes/me")
                    .hasRole("PACIENTE")
                .requestMatchers(HttpMethod.PUT, "/api/pacientes/me")
                    .hasRole("PACIENTE")
                .requestMatchers(HttpMethod.POST, "/api/pacientes")
                    .hasRole("PACIENTE")
                .requestMatchers(HttpMethod.GET, "/api/pacientes")
                    .hasRole("ADMIN")
                .requestMatchers(HttpMethod.GET, "/api/pacientes/*")
                    .hasRole("ADMIN")
                .requestMatchers(HttpMethod.DELETE, "/api/pacientes/*")
                    .hasRole("ADMIN")
                .requestMatchers("/api/pacientes", "/api/pacientes/**")
                    .denyAll()

                // Medicamentos asociados a tratamientos: PACIENTE
                .requestMatchers(
                    HttpMethod.GET,
                    "/api/tratamientos/*/medicamentos"
                ).hasRole("PACIENTE")

                .requestMatchers(
                    HttpMethod.POST,
                    "/api/tratamientos/*/medicamentos"
                ).hasRole("PACIENTE")

                .requestMatchers(
                    HttpMethod.PUT,
                    "/api/tratamiento-medicamentos/*"
                ).hasRole("PACIENTE")

                .requestMatchers(
                    HttpMethod.DELETE,
                    "/api/tratamiento-medicamentos/*"
                ).hasRole("PACIENTE")

                // Horarios de dosis: PACIENTE
                .requestMatchers(
                    HttpMethod.GET,
                    "/api/tratamiento-medicamentos/*/horarios"
                ).hasRole("PACIENTE")

                .requestMatchers(
                    HttpMethod.POST,
                    "/api/tratamiento-medicamentos/*/horarios"
                ).hasRole("PACIENTE")

                .requestMatchers(
                    HttpMethod.PUT,
                    "/api/horarios/*"
                ).hasRole("PACIENTE")

                .requestMatchers(
                    HttpMethod.DELETE,
                    "/api/horarios/*"
                ).hasRole("PACIENTE")

                // Registro de dosis: PACIENTE
                .requestMatchers(
                    HttpMethod.GET,
                    "/api/dosis/me"
                ).hasRole("PACIENTE")

                .requestMatchers(
                    HttpMethod.GET,
                    "/api/dosis/me/pendientes"
                ).hasRole("PACIENTE")

                .requestMatchers(
                    HttpMethod.POST,
                    "/api/horarios/*/dosis"
                ).hasRole("PACIENTE")

                .requestMatchers(
                    HttpMethod.POST,
                    "/api/dosis/*/tomar"
                ).hasRole("PACIENTE")

                .requestMatchers(
                    HttpMethod.POST,
                    "/api/dosis/*/omitir"
                ).hasRole("PACIENTE")

                // Alertas de farmacia
                .requestMatchers(
                    HttpMethod.GET,
                    "/api/alertas/farmacia/me"
                ).hasRole("FARMACIA")

                .requestMatchers(
                    HttpMethod.GET,
                    "/api/alertas/farmacia/me/no-leidas"
                ).hasRole("FARMACIA")

                .requestMatchers(
                    HttpMethod.GET,
                    "/api/alertas/farmacia/me/count"
                ).hasRole("FARMACIA")

                .requestMatchers(
                    HttpMethod.PUT,
                    "/api/alertas/farmacia/*/leida"
                ).hasRole("FARMACIA")

                // Alertas de pacientes
                .requestMatchers(
                    HttpMethod.GET,
                    "/api/alertas/me"
                ).hasRole("PACIENTE")

                .requestMatchers(
                    HttpMethod.GET,
                    "/api/alertas/me/no-leidas"
                ).hasRole("PACIENTE")

                .requestMatchers(
                    HttpMethod.GET,
                    "/api/alertas/me/count"
                ).hasRole("PACIENTE")

                .requestMatchers(
                    HttpMethod.PUT,
                    "/api/alertas/*/leida"
                ).hasRole("PACIENTE")

                // Bloquear cualquier otra ruta de alertas
                .requestMatchers("/api/alertas", "/api/alertas/**")
                    .denyAll()

                // Tratamientos
                .requestMatchers(HttpMethod.GET, "/api/tratamientos/me")
                    .hasRole("PACIENTE")
                .requestMatchers(HttpMethod.POST, "/api/tratamientos")
                    .hasRole("PACIENTE")
                .requestMatchers(HttpMethod.PUT, "/api/tratamientos/*")
                    .hasRole("PACIENTE")
                .requestMatchers(HttpMethod.GET, "/api/tratamientos")
                    .hasRole("ADMIN")
                .requestMatchers(HttpMethod.GET, "/api/tratamientos/*")
                    .hasRole("ADMIN")
                .requestMatchers(HttpMethod.DELETE, "/api/tratamientos/*")
                    .hasRole("ADMIN")
                .requestMatchers("/api/tratamientos", "/api/tratamientos/**")
                    .denyAll()

                .requestMatchers(HttpMethod.POST, "/api/tratamiento-medicamentos/*/finalizar").hasRole("PACIENTE")
                .anyRequest().authenticated()
            )

            .addFilterBefore(
                jwtAuthenticationFilter,
                UsernamePasswordAuthenticationFilter.class
            );

        return http.build();
    }
}
