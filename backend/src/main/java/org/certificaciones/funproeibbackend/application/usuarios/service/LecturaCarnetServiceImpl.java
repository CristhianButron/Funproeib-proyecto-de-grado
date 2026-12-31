package org.certificaciones.funproeibbackend.application.usuarios.service;

import lombok.RequiredArgsConstructor;
import org.certificaciones.funproeibbackend.application.port.LectorCarnet;
import org.certificaciones.funproeibbackend.application.port.SolicitudLecturaCarnet;
import org.certificaciones.funproeibbackend.application.usuarios.dto.LecturaCarnetResponse;
import org.certificaciones.funproeibbackend.application.usuarios.usecase.LecturaCarnetService;
import org.certificaciones.funproeibbackend.domain.exception.BusinessException;
import org.certificaciones.funproeibbackend.domain.exception.ResourceNotFoundException;
import org.certificaciones.funproeibbackend.domain.model.Usuario;
import org.certificaciones.funproeibbackend.domain.repository.LecturaCarnetRepository;
import org.certificaciones.funproeibbackend.domain.repository.UsuarioRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class LecturaCarnetServiceImpl implements LecturaCarnetService {

    private final UsuarioRepository usuarioRepository;
    private final LecturaCarnetRepository lecturaRepository;
    private final LectorCarnet lector;
    private final SolicitudLecturaCarnet solicitud;

    @Override
    @Transactional(readOnly = true)
    public LecturaCarnetResponse obtener(Long idUsuario) {
        return respuesta(buscarUsuario(idUsuario));
    }

    @Override
    @Transactional
    public LecturaCarnetResponse volverALeer(Long idUsuario) {
        Usuario usuario = buscarUsuario(idUsuario);
        if (!lector.habilitado()) {
            throw new BusinessException("La lectura automática del carnet está desactivada");
        }
        if (usuario.getRutaCarnetAnverso() == null || usuario.getRutaCarnetReverso() == null) {
            throw new BusinessException("No se puede leer el carnet: faltan las fotos");
        }
        solicitud.solicitar(idUsuario);
        return respuesta(usuario);
    }

    private LecturaCarnetResponse respuesta(Usuario usuario) {
        return LecturaCarnetResponse.de(lector.habilitado(), lecturaRepository.findById(usuario.getId()).orElse(null), usuario);
    }

    private Usuario buscarUsuario(Long id) {
        return usuarioRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Usuario no encontrado con id: " + id));
    }
}
