package org.certificaciones.funproeibbackend.application.usuarios.service;

import org.certificaciones.funproeibbackend.application.usuarios.dto.LoginRequest;
import org.certificaciones.funproeibbackend.application.usuarios.dto.UsuarioResponse;
import org.certificaciones.funproeibbackend.application.usuarios.usecase.AutenticacionService;
import org.certificaciones.funproeibbackend.application.port.CodificadorContrasena;
import org.certificaciones.funproeibbackend.application.port.GeneradorToken;
import org.certificaciones.funproeibbackend.domain.exception.BusinessException;
import org.certificaciones.funproeibbackend.domain.model.Usuario;
import org.certificaciones.funproeibbackend.domain.repository.UsuarioRepository;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.LocalDateTime;

@Service
@RequiredArgsConstructor
public class AutenticacionServiceImpl implements AutenticacionService {

    // Tras MAX_INTENTOS_FALLIDOS_LOGIN seguidos, la cuenta se bloquea por MINUTOS_BLOQUEO_LOGIN (evita probar contraseñas al voleo).
    private static final int MAX_INTENTOS_FALLIDOS_LOGIN = 3;
    private static final long MINUTOS_BLOQUEO_LOGIN = 15;

    private final UsuarioRepository usuarioRepository;
    private final CodificadorContrasena codificadorContrasena;
    private final GeneradorToken generadorToken;

    @Override
    // noRollbackFor: sin esto, la excepción de "credenciales incorrectas" revertiría el guardado del contador de intentos en esta misma transacción.
    @Transactional(noRollbackFor = BusinessException.class)
    public UsuarioResponse login(LoginRequest request) {
        Usuario usuario = usuarioRepository.findByCorreo(request.getCorreo())
                .orElseThrow(() -> new BusinessException("Correo o contraseña incorrectos"));

        if (usuario.getBloqueadoHasta() != null) {
            if (usuario.getBloqueadoHasta().isAfter(LocalDateTime.now())) {
                long minutosRestantes = Math.max(1, Duration.between(LocalDateTime.now(), usuario.getBloqueadoHasta()).toMinutes());
                throw new BusinessException("Cuenta bloqueada temporalmente por demasiados intentos fallidos. Vuelve a intentar en " + minutosRestantes + " minuto(s).");
            }
            usuario.setBloqueadoHasta(null);
            usuario.setIntentosFallidos(0);
        }

        if (!codificadorContrasena.coincide(request.getContrasena(), usuario.getContrasenaHash())) {
            int intentos = (usuario.getIntentosFallidos() == null ? 0 : usuario.getIntentosFallidos()) + 1;
            if (intentos >= MAX_INTENTOS_FALLIDOS_LOGIN) {
                usuario.setIntentosFallidos(0);
                usuario.setBloqueadoHasta(LocalDateTime.now().plusMinutes(MINUTOS_BLOQUEO_LOGIN));
                usuarioRepository.save(usuario);
                throw new BusinessException("Cuenta bloqueada temporalmente por demasiados intentos fallidos. Vuelve a intentar en " + MINUTOS_BLOQUEO_LOGIN + " minutos.");
            }
            usuario.setIntentosFallidos(intentos);
            usuarioRepository.save(usuario);
            throw new BusinessException("Correo o contraseña incorrectos. Te queda(n) " + (MAX_INTENTOS_FALLIDOS_LOGIN - intentos) + " intento(s) antes de que se bloquee la cuenta.");
        }

        if (usuario.getIntentosFallidos() != null && usuario.getIntentosFallidos() > 0) {
            usuario.setIntentosFallidos(0);
            usuarioRepository.save(usuario);
        }

        if (!Boolean.TRUE.equals(usuario.getEmailVerificado())) {
            throw new BusinessException("Debes verificar tu correo electrónico antes de iniciar sesión. Revisa tu bandeja de entrada.");
        }

        if (usuario.getMotivoCorreccion() != null) {
            throw new BusinessException("Debes corregir las fotos de tu carnet antes de iniciar sesión: te enviamos un correo con el motivo y el enlace para subirlas.");
        }

        if (!Boolean.TRUE.equals(usuario.getIdentidadVerificada())) {
            throw new BusinessException("Tu cuenta está en revisión: un administrador debe verificar la foto de tu carnet de identidad antes de que puedas iniciar sesión.");
        }

        if (Boolean.FALSE.equals(usuario.getActivo())) {
            throw new BusinessException("La cuenta está desactivada");
        }

        UsuarioResponse response = UsuarioMapper.mapToResponse(usuario);
        response.setToken(generadorToken.generarToken(usuario.getId(), usuario.getRol(), UsuarioMapper.permisosEfectivos(usuario), UsuarioMapper.programasAsignadosEfectivos(usuario)));
        return response;
    }
}
