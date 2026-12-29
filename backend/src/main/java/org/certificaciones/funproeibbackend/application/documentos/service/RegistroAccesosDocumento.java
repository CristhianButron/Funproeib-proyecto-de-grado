package org.certificaciones.funproeibbackend.application.documentos.service;

import lombok.RequiredArgsConstructor;
import org.certificaciones.funproeibbackend.application.documentos.dto.AccesoDocumentoResponse;
import org.certificaciones.funproeibbackend.application.port.UsuarioActual;
import org.certificaciones.funproeibbackend.domain.model.AccesoDocumento;
import org.certificaciones.funproeibbackend.domain.model.Usuario;
import org.certificaciones.funproeibbackend.domain.model.enums.AccionDocumento;
import org.certificaciones.funproeibbackend.domain.repository.AccesoDocumentoRepository;
import org.certificaciones.funproeibbackend.domain.repository.UsuarioRepository;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

// Registra lo que se pide al sistema; no puede saber qué se hace después con un archivo ya descargado.
@Service
@RequiredArgsConstructor
public class RegistroAccesosDocumento {

    private final AccesoDocumentoRepository accesoRepository;
    private final UsuarioActual usuarioActual;
    private final UsuarioRepository usuarioRepository;

    public void registrar(Long idDocumento, int numeroVersion, AccionDocumento accion) {
        Long idUsuario = usuarioActual.id().orElse(null);
        accesoRepository.save(AccesoDocumento.builder()
                .idDocumento(idDocumento)
                .numeroVersion(numeroVersion)
                .accion(accion)
                .idUsuario(idUsuario)
                .nombreUsuario(idUsuario == null ? null
                        : usuarioRepository.findById(idUsuario).map(Usuario::getNombreCompleto).orElse(null))
                .fecha(LocalDateTime.now())
                .build());
    }

    public List<AccesoDocumentoResponse> listar(Long idDocumento) {
        return accesoRepository.findTop50ByIdDocumentoOrderByIdDesc(idDocumento).stream()
                .map(a -> new AccesoDocumentoResponse(a.getNumeroVersion(), a.getAccion(), a.getNombreUsuario(), a.getFecha()))
                .toList();
    }
}
