package org.certificaciones.funproeibbackend.application.usuarios.service;

import org.certificaciones.funproeibbackend.application.usuarios.dto.AdminCambiarPasswordRequest;
import org.certificaciones.funproeibbackend.application.usuarios.dto.CambiarPasswordObligatorioRequest;
import org.certificaciones.funproeibbackend.application.usuarios.dto.CambiarPasswordRequest;
import org.certificaciones.funproeibbackend.application.usuarios.dto.RestablecerPasswordRequest;
import org.certificaciones.funproeibbackend.application.usuarios.usecase.ContrasenaService;
import org.certificaciones.funproeibbackend.application.port.CodificadorContrasena;
import org.certificaciones.funproeibbackend.application.port.EmailService;
import org.certificaciones.funproeibbackend.domain.exception.BusinessException;
import org.certificaciones.funproeibbackend.domain.exception.ResourceNotFoundException;
import org.certificaciones.funproeibbackend.domain.model.Usuario;
import org.certificaciones.funproeibbackend.domain.model.enums.RolUsuario;
import org.certificaciones.funproeibbackend.domain.repository.UsuarioRepository;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class ContrasenaServiceImpl implements ContrasenaService {

    private static final int HORAS_VALIDEZ_TOKEN_RECUPERACION = 1;

    private final UsuarioRepository usuarioRepository;
    private final CodificadorContrasena codificadorContrasena;
    private final EmailService emailService;

    @Override
    @Transactional
    public void cambiarPassword(CambiarPasswordRequest request) {
        Usuario usuario = usuarioRepository.findById(request.getIdUsuario())
                .orElseThrow(() -> new ResourceNotFoundException("Usuario no encontrado con id: " + request.getIdUsuario()));

        if (!codificadorContrasena.coincide(request.getContrasenaActual(), usuario.getContrasenaHash())) {
            throw new BusinessException("La contraseña actual no es correcta");
        }

        usuario.setContrasenaHash(codificadorContrasena.codificar(request.getContrasenaNueva()));
        usuario.setDebeCambiarPassword(false);
        usuarioRepository.save(usuario);
    }

    @Override
    @Transactional
    public void cambiarPasswordObligatorio(CambiarPasswordObligatorioRequest request) {
        Usuario usuario = usuarioRepository.findById(request.getIdUsuario())
                .orElseThrow(() -> new ResourceNotFoundException("Usuario no encontrado con id: " + request.getIdUsuario()));

        // No pide la contraseña actual: solo vale para quien tiene pendiente el cambio obligatorio del primer ingreso.
        if (!Boolean.TRUE.equals(usuario.getDebeCambiarPassword())) {
            throw new BusinessException("Esta operación es solo para el cambio de contraseña obligatorio del primer ingreso");
        }

        usuario.setContrasenaHash(codificadorContrasena.codificar(request.getContrasenaNueva()));
        usuario.setDebeCambiarPassword(false);
        usuarioRepository.save(usuario);
    }

    // Cambio de contraseña disparado por un ADMIN (p. ej. alguien ya no tiene acceso a su correo); no aplica a otro ADMIN.
    @Override
    @Transactional
    public void cambiarPasswordAdmin(Long id, AdminCambiarPasswordRequest request) {
        Usuario usuario = buscarUsuario(id);
        if (usuario.getRol() == RolUsuario.ADMIN) {
            throw new BusinessException("No se puede cambiar la contraseña de otro administrador desde este panel");
        }

        usuario.setContrasenaHash(codificadorContrasena.codificar(request.getContrasenaNueva()));
        usuario.setDebeCambiarPassword(false);
        usuarioRepository.save(usuario);
    }

    @Override
    @Transactional
    public void solicitarRecuperacionPassword(String correo) {
        // A propósito no revela si el correo existe o no; el controlador siempre responde 204 pase lo que pase.
        usuarioRepository.findByCorreo(correo).ifPresent(usuario -> {
            usuario.setTokenRecuperacion(UUID.randomUUID().toString());
            usuario.setTokenRecuperacionExpira(LocalDateTime.now().plusHours(HORAS_VALIDEZ_TOKEN_RECUPERACION));
            usuarioRepository.save(usuario);
            emailService.enviarRecuperacionPassword(usuario.getCorreo(), usuario.getNombre(), usuario.getTokenRecuperacion());
        });
    }

    @Override
    @Transactional
    public void restablecerPassword(RestablecerPasswordRequest request) {
        Usuario usuario = usuarioRepository.findByTokenRecuperacion(request.getToken())
                .orElseThrow(() -> new BusinessException("El enlace para restablecer la contraseña no es válido"));

        if (usuario.getTokenRecuperacionExpira() == null || usuario.getTokenRecuperacionExpira().isBefore(LocalDateTime.now())) {
            throw new BusinessException("El enlace para restablecer la contraseña expiró. Solicita uno nuevo.");
        }

        usuario.setContrasenaHash(codificadorContrasena.codificar(request.getContrasenaNueva()));
        usuario.setDebeCambiarPassword(false);
        usuario.setTokenRecuperacion(null);
        usuario.setTokenRecuperacionExpira(null);
        usuarioRepository.save(usuario);
    }

    private Usuario buscarUsuario(Long id) {
        return usuarioRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Usuario no encontrado con id: " + id));
    }
}
