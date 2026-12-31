package org.certificaciones.funproeibbackend.application.usuarios.service;

import org.certificaciones.funproeibbackend.application.comun.dto.ArchivoDescargable;
import org.certificaciones.funproeibbackend.application.usuarios.dto.MedicionRevision;
import org.certificaciones.funproeibbackend.application.usuarios.dto.UsuarioResponse;
import org.certificaciones.funproeibbackend.application.usuarios.usecase.IdentidadService;
import org.certificaciones.funproeibbackend.application.port.AlmacenamientoArchivos;
import org.certificaciones.funproeibbackend.application.port.EmailService;
import org.certificaciones.funproeibbackend.domain.exception.BusinessException;
import org.certificaciones.funproeibbackend.domain.exception.ResourceNotFoundException;
import org.certificaciones.funproeibbackend.domain.model.Usuario;
import org.certificaciones.funproeibbackend.domain.model.enums.DecisionIdentidad;
import org.certificaciones.funproeibbackend.domain.repository.TiempoRevisionRepository;
import org.certificaciones.funproeibbackend.domain.repository.UsuarioRepository;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

// Revisión humana del carnet que un postulante cargó al registrarse.
@Service
@RequiredArgsConstructor
public class IdentidadServiceImpl implements IdentidadService {

    private final UsuarioRepository usuarioRepository;
    private final EmailService emailService;
    private final AlmacenamientoArchivos almacenamiento;
    private final BajaDeCuentaService bajaDeCuenta;
    private final TiempoRevisionRepository tiempoRepository;

    @Override
    @Transactional(readOnly = true)
    public ArchivoDescargable obtenerCarnet(Long id, boolean anverso) {
        Usuario usuario = buscarUsuario(id);
        String ruta = anverso ? usuario.getRutaCarnetAnverso() : usuario.getRutaCarnetReverso();
        if (ruta == null) {
            throw new ResourceNotFoundException("Este usuario no tiene foto de carnet (" + (anverso ? "anverso" : "reverso") + ") cargada");
        }

        String nombreArchivo = ruta.substring(ruta.lastIndexOf('/') + 1);
        return almacenamiento.obtener(ruta, nombreArchivo,
                "La foto del carnet ya no está disponible en el servidor", "No se pudo leer la foto del carnet");
    }

    // Filtra en memoria: en SQL, "<> true" no incluye las filas con NULL (cuentas sembradas antes de este campo).
    @Override
    @Transactional(readOnly = true)
    public List<UsuarioResponse> listarPendientesIdentidad() {
        return usuarioRepository.findAllConUbicacion().stream()
                .filter(u -> !Boolean.TRUE.equals(u.getIdentidadVerificada()))
                // Mientras su enlace esté vigente se espera a la persona, no al administrador. Si se le pasó, vuelve a aparecer.
                .filter(u -> !u.puedeCorregir(LocalDateTime.now()))
                .map(UsuarioMapper::mapToResponse)
                .toList();
    }

    @Override
    @Transactional
    public UsuarioResponse verificarIdentidad(Long id, MedicionRevision medicion) {
        Usuario usuario = buscarUsuario(id);
        if (usuario.getRutaCarnetAnverso() == null || usuario.getRutaCarnetReverso() == null) {
            throw new BusinessException("No se puede verificar la identidad: faltan las fotos del carnet");
        }
        usuario.verificarIdentidad();
        medicion.aTiempo(DecisionIdentidad.VERIFICADA).ifPresent(tiempoRepository::save);
        return UsuarioMapper.mapToResponse(usuarioRepository.save(usuario));
    }

    // Se considera falsificación de identidad: da de baja la cuenta completa (irreversible) y avisa por correo.
    @Override
    @Transactional
    public void rechazarIdentidad(Long id, MedicionRevision medicion) {
        Usuario usuario = buscarUsuario(id);
        String correo = usuario.getCorreo();
        String nombre = usuario.getNombre();

        bajaDeCuenta.eliminarConSusDatos(usuario);
        medicion.aTiempo(DecisionIdentidad.RECHAZADA).ifPresent(tiempoRepository::save);

        emailService.enviarRechazoIdentidad(correo, nombre);
    }

    private Usuario buscarUsuario(Long id) {
        return usuarioRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Usuario no encontrado con id: " + id));
    }
}
