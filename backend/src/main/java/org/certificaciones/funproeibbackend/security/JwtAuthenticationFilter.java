package org.certificaciones.funproeibbackend.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.lang.NonNull;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

/**
 * Lee el header "Authorization: Bearer <token>" de cada petición. Si el
 * token es válido, deja al usuario autenticado para el resto del filtro de
 * seguridad (con su id como "name", "ROLE_<rol>" como autoridad, y además
 * "PERM_<permiso>" por cada permiso del token -solo EVALUADOR los trae-). Si
 * no viene token, o es inválido, simplemente sigue sin autenticar — es
 * SecurityConfig quien decide después si esa ruta necesitaba estarlo.
 *
 * Los programas asignados (también solo EVALUADOR) no son una autoridad de
 * ruta -son datos para filtrar/validar id por id dentro de cada servicio,
 * ver AccesoProgramaService-, así que van en "details" del Authentication en
 * vez de como GrantedAuthority.
 */
@Component
@RequiredArgsConstructor
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private final JwtService jwtService;

    @Override
    protected void doFilterInternal(
            @NonNull HttpServletRequest request,
            @NonNull HttpServletResponse response,
            @NonNull FilterChain filterChain) throws ServletException, IOException {

        String header = request.getHeader("Authorization");
        if (header != null && header.startsWith("Bearer ")) {
            String token = header.substring(7);
            jwtService.validar(token).ifPresent(datos -> {
                List<GrantedAuthority> authorities = new ArrayList<>();
                authorities.add(new SimpleGrantedAuthority("ROLE_" + datos.rol().name()));
                datos.permisos().forEach(permiso -> authorities.add(new SimpleGrantedAuthority("PERM_" + permiso.name())));
                var auth = new UsernamePasswordAuthenticationToken(
                        String.valueOf(datos.idUsuario()), null, authorities);
                auth.setDetails(datos.programasAsignados());
                SecurityContextHolder.getContext().setAuthentication(auth);
            });
        }

        filterChain.doFilter(request, response);
    }
}
