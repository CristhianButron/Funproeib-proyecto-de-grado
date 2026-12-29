package org.certificaciones.funproeibbackend.infrastructure.config;

import org.certificaciones.funproeibbackend.infrastructure.security.JwtAuthenticationFilter;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import java.util.Arrays;
import java.util.List;

// JWT por ruta (ver JwtAuthenticationFilter): ADMIN pasa siempre, EVALUADOR según su permiso puntual (PERM_<permiso>); acceso a recursos propios se valida aparte con @PreAuthorize en cada controlador.
@Configuration
@EnableMethodSecurity
@RequiredArgsConstructor
public class SecurityConfig {

    private final JwtAuthenticationFilter jwtAuthenticationFilter;

    // Orígenes permitidos (coma-separados); en producción usar APP_CORS_ORIGENES con el dominio real del frontend.
    @Value("${app.cors.origenes}")
    private String corsOrigenes;

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http
                .cors(cors -> cors.configurationSource(corsConfigurationSource()))
                .csrf(AbstractHttpConfigurer::disable)
                .sessionManagement(sm -> sm.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers(HttpMethod.OPTIONS, "/**").permitAll()
                        .requestMatchers("/v3/api-docs/**", "/swagger-ui/**", "/swagger-ui.html").permitAll()

                        // Público: registro, login y recuperación de contraseña sin sesión.
                        .requestMatchers(HttpMethod.POST, "/api/usuarios/registro", "/api/usuarios/login",
                                "/api/usuarios/reenviar-verificacion", "/api/usuarios/olvide-password",
                                "/api/usuarios/restablecer-password").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/usuarios/verificar-correo").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/ubicaciones/**").permitAll()

                        // Público: landing, convocatoria completa y sus requisitos de documentos.
                        .requestMatchers(HttpMethod.GET, "/api/programas", "/api/programas/*").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/req-documentos/programa/*").permitAll()

                        // Solo administrador: usuarios, lista negra y verificación de documentos.
                        .requestMatchers(HttpMethod.GET, "/api/usuarios", "/api/usuarios/pagina", "/api/usuarios/pendientes-identidad").hasRole("ADMIN")
                        .requestMatchers(HttpMethod.PATCH, "/api/usuarios/*/rol", "/api/usuarios/*/activo",
                                "/api/usuarios/*/permisos",
                                "/api/usuarios/*/identidad/**", "/api/usuarios/*/contrasena").hasRole("ADMIN")
                        .requestMatchers(HttpMethod.GET, "/api/usuarios/*/carnet/**").hasRole("ADMIN")
                        .requestMatchers(HttpMethod.DELETE, "/api/usuarios/*").hasRole("ADMIN")
                        .requestMatchers("/api/lista-negra/**", "/api/correos/**").hasRole("ADMIN")
                        // Quién ve/califica cada programa (ver AccesoProgramaService): ADMIN-only, distinto de PERM_PROGRAMAS_EDITAR.
                        .requestMatchers("/api/programas/*/evaluadores-asignados").hasRole("ADMIN")
                        .requestMatchers(HttpMethod.PATCH, "/api/documentos/*/verificar",
                                "/api/documentos/postulacion/*/verificar-todos").hasRole("ADMIN")

                        // Crear/editar programas, preguntas, requisitos y criterios (mismo formulario, ver programa-form.ts): ADMIN o PERM_PROGRAMAS_EDITAR.
                        .requestMatchers(HttpMethod.POST, "/api/programas", "/api/programas/*/nueva-edicion", "/api/preguntas", "/api/req-documentos", "/api/criterios")
                        .hasAnyAuthority("ROLE_ADMIN", "PERM_PROGRAMAS_EDITAR")
                        .requestMatchers(HttpMethod.PUT, "/api/programas/**", "/api/req-documentos/**", "/api/criterios/**")
                        .hasAnyAuthority("ROLE_ADMIN", "PERM_PROGRAMAS_EDITAR")
                        .requestMatchers(HttpMethod.PATCH, "/api/criterios/**")
                        .hasAnyAuthority("ROLE_ADMIN", "PERM_PROGRAMAS_EDITAR")
                        .requestMatchers(HttpMethod.DELETE, "/api/preguntas/**", "/api/req-documentos/**", "/api/criterios/**")
                        .hasAnyAuthority("ROLE_ADMIN", "PERM_PROGRAMAS_EDITAR")
                        .requestMatchers(HttpMethod.GET, "/api/criterios")
                        .hasAnyAuthority("ROLE_ADMIN", "PERM_PROGRAMAS_EDITAR")

                        // Postulantes/Beneficiarios/Evaluaciones/Reportes por permiso puntual (ver Permiso/JwtAuthenticationFilter).
                        .requestMatchers(HttpMethod.GET, "/api/postulaciones/programa/**")
                        // Mismo endpoint usado por Postulantes/Beneficiarios/Evaluaciones: acepta cualquiera de los tres "_VER".
                        .hasAnyAuthority("ROLE_ADMIN", "PERM_POSTULANTES_VER", "PERM_BENEFICIARIOS_VER", "PERM_EVALUACIONES_VER")
                        // Cola de pendientes en Evaluaciones: junta todos los programas, por eso solo acepta PERM_EVALUACIONES_VER.
                        .requestMatchers(HttpMethod.GET, "/api/postulaciones/estado/**")
                        .hasAnyAuthority("ROLE_ADMIN", "PERM_EVALUACIONES_VER")
                        // Decidir postulación: lo usan tanto Postulantes como Evaluaciones tras calificar.
                        .requestMatchers(HttpMethod.PATCH, "/api/postulaciones/*/estado")
                        .hasAnyAuthority("ROLE_ADMIN", "PERM_POSTULANTES_EDITAR", "PERM_EVALUACIONES_EDITAR")
                        .requestMatchers(HttpMethod.PATCH, "/api/postulaciones/*/aprovechamiento")
                        .hasAnyAuthority("ROLE_ADMIN", "PERM_BENEFICIARIOS_EDITAR")
                        .requestMatchers(HttpMethod.POST, "/api/evaluaciones").hasAnyAuthority("ROLE_ADMIN", "PERM_EVALUACIONES_EDITAR")
                        .requestMatchers(HttpMethod.PUT, "/api/evaluaciones/**").hasAnyAuthority("ROLE_ADMIN", "PERM_EVALUACIONES_EDITAR")
                        .requestMatchers(HttpMethod.GET, "/api/evaluaciones/**").hasAnyAuthority("ROLE_ADMIN", "PERM_EVALUACIONES_VER")
                        .requestMatchers(HttpMethod.GET, "/api/criterios/activos").hasAnyAuthority("ROLE_ADMIN", "PERM_EVALUACIONES_VER")
                        .requestMatchers("/api/reportes/**").hasAnyAuthority("ROLE_ADMIN", "PERM_REPORTES_VER")

                        // Cualquier logueado: uso propio del portal; el dueño del recurso se valida con @PreAuthorize en el controlador.
                        .anyRequest().authenticated()
                )
                .addFilterBefore(jwtAuthenticationFilter, UsernamePasswordAuthenticationFilter.class);
        return http.build();
    }

    @Bean
    public CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration config = new CorsConfiguration();
        config.setAllowedOrigins(Arrays.stream(corsOrigenes.split(","))
                .map(String::strip)
                .filter(origen -> !origen.isBlank())
                .toList());
        config.setAllowedMethods(List.of("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"));
        config.setAllowedHeaders(List.of("*"));
        config.setAllowCredentials(true);
        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", config);
        return source;
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }
}
