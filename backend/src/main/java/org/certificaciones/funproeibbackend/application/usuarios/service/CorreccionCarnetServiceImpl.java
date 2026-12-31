package org.certificaciones.funproeibbackend.application.usuarios.service;

import lombok.RequiredArgsConstructor;
import org.certificaciones.funproeibbackend.application.comun.dto.ArchivoSubido;
import org.certificaciones.funproeibbackend.application.port.AlmacenamientoArchivos;
import org.certificaciones.funproeibbackend.application.port.EmailService;
import org.certificaciones.funproeibbackend.application.port.LectorCarnet;
import org.certificaciones.funproeibbackend.application.port.SolicitudLecturaCarnet;
import org.certificaciones.funproeibbackend.application.usuarios.dto.CorreccionPendienteResponse;
import org.certificaciones.funproeibbackend.application.usuarios.dto.MedicionRevision;
import org.certificaciones.funproeibbackend.application.usuarios.dto.PedirCorreccionRequest;
import org.certificaciones.funproeibbackend.application.usuarios.dto.UsuarioResponse;
import org.certificaciones.funproeibbackend.application.usuarios.usecase.CorreccionCarnetService;
import org.certificaciones.funproeibbackend.domain.exception.BusinessException;
import org.certificaciones.funproeibbackend.domain.exception.ResourceNotFoundException;
import org.certificaciones.funproeibbackend.domain.model.Usuario;
import org.certificaciones.funproeibbackend.domain.model.enums.DecisionIdentidad;
import org.certificaciones.funproeibbackend.domain.repository.LecturaCarnetRepository;
import org.certificaciones.funproeibbackend.domain.repository.TiempoRevisionRepository;
import org.certificaciones.funproeibbackend.domain.repository.UsuarioRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

// Pide fotos nuevas del carnet sin eliminar la cuenta. Sin identidad verificada no se puede iniciar sesión,
// así que la persona las sube con un enlace que solo llega a su correo.
@Service
@RequiredArgsConstructor
public class CorreccionCarnetServiceImpl implements CorreccionCarnetService {

    private final UsuarioRepository usuarioRepository;
    private final TiempoRevisionRepository tiempoRepository;
    private final LecturaCarnetRepository lecturaRepository;
    private final LectorCarnet lector;
    private final SolicitudLecturaCarnet solicitudLectura;
    private final AlmacenamientoArchivos almacenamiento;
    private final EmailService emailService;

    @Override
    @Transactional
    public UsuarioResponse pedir(Long idUsuario, PedirCorreccionRequest request) {
        Usuario usuario = usuarioRepository.findById(idUsuario)
                .orElseThrow(() -> new ResourceNotFoundException("Usuario no encontrado con id: " + idUsuario));
        usuario.pedirCorreccion(request.motivo(), LocalDateTime.now());
        new MedicionRevision(request.segundos(), Boolean.TRUE.equals(request.conOcr())).aTiempo(DecisionIdentidad.CORRECCION).ifPresent(tiempoRepository::save);
        emailService.enviarCorreccionCarnet(usuario.getCorreo(), usuario.getNombre(), usuario.getMotivoCorreccion(),
                usuario.getTokenCorreccion(), usuario.getTokenCorreccionExpira());
        return UsuarioMapper.mapToResponse(usuarioRepository.save(usuario));
    }

    @Override
    @Transactional(readOnly = true)
    public CorreccionPendienteResponse consultar(String token) {
        Usuario usuario = buscarPorToken(token);
        return new CorreccionPendienteResponse(usuario.getMotivoCorreccion(), usuario.getTokenCorreccionExpira());
    }

    @Override
    @Transactional
    public void entregar(String token, ArchivoSubido carnetAnverso, ArchivoSubido carnetReverso) {
        Usuario usuario = buscarPorToken(token);
        FotosCarnet.validar(carnetAnverso, "anverso");
        FotosCarnet.validar(carnetReverso, "reverso");

        eliminarFoto(usuario.getRutaCarnetAnverso());
        eliminarFoto(usuario.getRutaCarnetReverso());
        usuario.setRutaCarnetAnverso(FotosCarnet.guardar(almacenamiento, usuario.getId(), "anverso", carnetAnverso));
        usuario.setRutaCarnetReverso(FotosCarnet.guardar(almacenamiento, usuario.getId(), "reverso", carnetReverso));
        usuario.cerrarCorreccion();
        usuarioRepository.save(usuario);

        // Con la lectura desactivada no se pide otra: no debe quedar a la vista la de las fotos anteriores.
        if (!lector.habilitado()) {
            lecturaRepository.deleteByIdUsuario(usuario.getId());
        }
        solicitudLectura.solicitar(usuario.getId());
    }

    private Usuario buscarPorToken(String token) {
        Usuario usuario = usuarioRepository.findByTokenCorreccion(token)
                .orElseThrow(() -> new BusinessException("Este enlace no es válido o ya se usó"));
        if (!usuario.puedeCorregir(LocalDateTime.now())) {
            throw new BusinessException("Este enlace venció. Escribe al equipo de FUNPROEIB ANDES para que te envíe uno nuevo.");
        }
        return usuario;
    }

    private void eliminarFoto(String ruta) {
        if (ruta != null) {
            almacenamiento.eliminar(ruta, "No se pudo borrar una foto de carnet reemplazada");
        }
    }
}
