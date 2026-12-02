package org.certificaciones.funproeibbackend.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.certificaciones.funproeibbackend.model.enums.Permiso;
import org.certificaciones.funproeibbackend.model.enums.RolUsuario;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Date;
import java.util.EnumSet;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Genera y valida los JWT que identifican la sesión de un usuario ante la
 * API. El token lleva el id, el rol y (solo para EVALUADOR) los permisos
 * del usuario en sus claims; no hace falta volver a consultar la base en
 * cada petición para saber quién es ni qué puede hacer (el rol/permisos
 * pueden quedar desactualizados hasta que el token expire si un admin los
 * cambia a alguien con sesión activa, algo aceptable dada la duración corta
 * del token).
 */
@Service
public class JwtService {

    private final SecretKey clave;
    private final long expiracionMinutos;

    public JwtService(
            @Value("${app.jwt.secret}") String secreto,
            @Value("${app.jwt.expiracion-minutos:480}") long expiracionMinutos) {
        this.clave = Keys.hmacShaKeyFor(secreto.getBytes(StandardCharsets.UTF_8));
        this.expiracionMinutos = expiracionMinutos;
    }

    public String generarToken(Long idUsuario, RolUsuario rol, Set<Permiso> permisos, Set<Long> programasAsignados) {
        Date ahora = new Date();
        Date expira = new Date(ahora.getTime() + expiracionMinutos * 60_000);
        String permisosClaim = permisos.stream().map(Enum::name).collect(Collectors.joining(","));
        String programasClaim = programasAsignados.stream().map(String::valueOf).collect(Collectors.joining(","));
        return Jwts.builder()
                .subject(String.valueOf(idUsuario))
                .claim("rol", rol.name())
                .claim("permisos", permisosClaim)
                .claim("programas", programasClaim)
                .issuedAt(ahora)
                .expiration(expira)
                .signWith(clave)
                .compact();
    }

    /** Devuelve los datos del token si es válido y no expiró; vacío si no. */
    public Optional<DatosToken> validar(String token) {
        try {
            Claims claims = Jwts.parser().verifyWith(clave).build()
                    .parseSignedClaims(token).getPayload();
            Long idUsuario = Long.valueOf(claims.getSubject());
            RolUsuario rol = RolUsuario.valueOf(claims.get("rol", String.class));
            Set<Permiso> permisos = parsearPermisos(claims.get("permisos", String.class));
            Set<Long> programasAsignados = parsearProgramas(claims.get("programas", String.class));
            return Optional.of(new DatosToken(idUsuario, rol, permisos, programasAsignados));
        } catch (JwtException | IllegalArgumentException e) {
            return Optional.empty();
        }
    }

    private Set<Permiso> parsearPermisos(String claim) {
        if (claim == null || claim.isBlank()) {
            return EnumSet.noneOf(Permiso.class);
        }
        return Arrays.stream(claim.split(","))
                .map(Permiso::valueOf)
                .collect(Collectors.toCollection(() -> EnumSet.noneOf(Permiso.class)));
    }

    private Set<Long> parsearProgramas(String claim) {
        if (claim == null || claim.isBlank()) {
            return Set.of();
        }
        return Arrays.stream(claim.split(","))
                .map(Long::valueOf)
                .collect(Collectors.toSet());
    }

    public record DatosToken(Long idUsuario, RolUsuario rol, Set<Permiso> permisos, Set<Long> programasAsignados) {
    }
}
