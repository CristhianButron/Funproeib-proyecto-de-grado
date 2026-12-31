package org.certificaciones.funproeibbackend.application.postulaciones.service;

import lombok.RequiredArgsConstructor;
import org.certificaciones.funproeibbackend.application.port.AccesoPrograma;
import org.certificaciones.funproeibbackend.application.port.UsuarioActual;
import org.certificaciones.funproeibbackend.application.postulaciones.dto.AvanceModuloRequest;
import org.certificaciones.funproeibbackend.application.postulaciones.dto.AvanceModuloResponse;
import org.certificaciones.funproeibbackend.application.postulaciones.dto.MiProgramaResponse;
import org.certificaciones.funproeibbackend.application.postulaciones.dto.ParticipacionResponse;
import org.certificaciones.funproeibbackend.application.postulaciones.dto.SeguimientoResponse;
import org.certificaciones.funproeibbackend.application.postulaciones.usecase.SeguimientoService;
import org.certificaciones.funproeibbackend.domain.exception.ResourceNotFoundException;
import org.certificaciones.funproeibbackend.domain.model.AvanceModulo;
import org.certificaciones.funproeibbackend.domain.model.Modulo;
import org.certificaciones.funproeibbackend.domain.model.Postulacion;
import org.certificaciones.funproeibbackend.domain.model.Programa;
import org.certificaciones.funproeibbackend.domain.model.ResumenAvance;
import org.certificaciones.funproeibbackend.domain.model.Usuario;
import org.certificaciones.funproeibbackend.domain.model.enums.EstadoAprovechamiento;
import org.certificaciones.funproeibbackend.domain.model.enums.EstadoModulo;
import org.certificaciones.funproeibbackend.domain.model.enums.EstadoPostulacion;
import org.certificaciones.funproeibbackend.domain.repository.AvanceModuloRepository;
import org.certificaciones.funproeibbackend.domain.repository.PostulacionRepository;
import org.certificaciones.funproeibbackend.domain.repository.UsuarioRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class SeguimientoServiceImpl implements SeguimientoService {

    private final PostulacionRepository postulacionRepository;
    private final AvanceModuloRepository avanceRepository;
    private final UsuarioRepository usuarioRepository;
    private final AccesoPrograma accesoPrograma;
    private final UsuarioActual usuarioActual;

    @Override
    @Transactional(readOnly = true)
    public SeguimientoResponse obtener(Long idPostulacion) {
        Postulacion postulacion = postulacionRepository.findById(idPostulacion).orElseThrow(() -> noEncontrada(idPostulacion));
        accesoPrograma.verificarAcceso(postulacion.getPrograma().getId());
        return seguimiento(postulacion);
    }

    @Override
    @Transactional
    public SeguimientoResponse registrar(Long idPostulacion, Long idModulo, AvanceModuloRequest request) {
        // Con la fila bloqueada, dos registros simultáneos no crean dos avances del mismo módulo.
        Postulacion postulacion = postulacionRepository.findByIdParaActualizar(idPostulacion).orElseThrow(() -> noEncontrada(idPostulacion));
        accesoPrograma.verificarAcceso(postulacion.getPrograma().getId());
        Modulo modulo = postulacion.getPrograma().getModulos().stream().filter(m -> m.getId().equals(idModulo)).findFirst()
                .orElseThrow(() -> new ResourceNotFoundException("El programa no tiene un módulo con id: " + idModulo));

        AvanceModulo nuevo = AvanceModulo.de(postulacion, modulo);
        AvanceModulo avance = avanceRepository.findByPostulacionIdAndModuloId(idPostulacion, idModulo).orElse(nuevo);
        avance.registrar(request.estado(), request.nota(), request.evidencia());
        Long idUsuario = usuarioActual.id().orElse(null);
        avance.firmar(idUsuario, idUsuario == null ? null
                : usuarioRepository.findById(idUsuario).map(Usuario::getNombreCompleto).orElse(null), LocalDateTime.now());
        avanceRepository.save(avance);
        return seguimiento(postulacion);
    }

    @Override
    @Transactional(readOnly = true)
    public List<ParticipacionResponse> listarPorPrograma(Long idPrograma) {
        accesoPrograma.verificarAcceso(idPrograma);
        return participaciones(postulacionRepository.findByProgramaId(idPrograma));
    }

    @Override
    @Transactional(readOnly = true)
    public List<ParticipacionResponse> listarPorUsuario(Long idUsuario) {
        // Recorta a los programas asignados si quien consulta es un evaluador restringido.
        return participaciones(accesoPrograma.filtrarPorAsignacion(
                postulacionRepository.findByUsuarioId(idUsuario), p -> p.getPrograma().getId()));
    }

    private List<ParticipacionResponse> participaciones(List<Postulacion> postulaciones) {
        List<Postulacion> aceptadas = aceptadasRecientesPrimero(postulaciones);
        Map<Long, List<AvanceModulo>> avances = avancesDe(aceptadas);
        return aceptadas.stream()
                .map(p -> participacion(p, avances.getOrDefault(p.getId(), List.of())))
                .toList();
    }

    private static List<Postulacion> aceptadasRecientesPrimero(List<Postulacion> postulaciones) {
        return postulaciones.stream()
                .filter(p -> p.getEstado() == EstadoPostulacion.ACEPTADA)
                .sorted(Comparator.comparing((Postulacion p) -> p.getPrograma().getFechaInicio()).reversed())
                .toList();
    }

    // Una sola consulta para todas, en vez de una por postulación.
    private Map<Long, List<AvanceModulo>> avancesDe(List<Postulacion> postulaciones) {
        return avanceRepository.findByPostulacionIdIn(postulaciones.stream().map(Postulacion::getId).toList())
                .stream().collect(Collectors.groupingBy(a -> a.getPostulacion().getId()));
    }

    @Override
    @Transactional(readOnly = true)
    public List<MiProgramaResponse> listarMios() {
        List<Postulacion> mias = aceptadasRecientesPrimero(postulacionRepository.findByUsuarioId(usuarioActual.id().orElseThrow()));
        Map<Long, List<AvanceModulo>> avances = avancesDe(mias);
        return mias.stream().map(p -> miPrograma(p, avances.getOrDefault(p.getId(), List.of()))).toList();
    }

    private static MiProgramaResponse miPrograma(Postulacion p, List<AvanceModulo> avances) {
        Programa programa = p.getPrograma();
        Map<Long, EstadoModulo> estados = avances.stream().collect(Collectors.toMap(a -> a.getModulo().getId(), AvanceModulo::getEstado));
        return new MiProgramaResponse(p.getId(), programa.getNombre(), programa.getTipo(), programa.getEdicion(), programa.getFechaInicio(),
                programa.getFechaFin(), programa.haFinalizado(LocalDate.now()), EstadoAprovechamiento.valueOf(p.getEstadoAprovechamiento()),
                ResumenAvance.calcular(programa.getModulos().size(), avances),
                programa.getModulos().stream()
                        .map(m -> new MiProgramaResponse.MiModulo(m.getNombre(), estados.getOrDefault(m.getId(), EstadoModulo.SIN_INFORMACION)))
                        .toList());
    }

    private ParticipacionResponse participacion(Postulacion p, List<AvanceModulo> avances) {
        Programa programa = p.getPrograma();
        return new ParticipacionResponse(p.getId(), p.getUsuario().getId(), programa.getNombre(), programa.getTipo(), programa.getEdicion(),
                programa.getFechaInicio(), programa.getFechaFin(), EstadoAprovechamiento.valueOf(p.getEstadoAprovechamiento()),
                ResumenAvance.calcular(programa.getModulos().size(), avances));
    }

    private SeguimientoResponse seguimiento(Postulacion postulacion) {
        List<Modulo> modulos = postulacion.getPrograma().getModulos();
        List<AvanceModulo> avances = avanceRepository.findByPostulacionId(postulacion.getId());
        Map<Long, AvanceModulo> porModulo = avances.stream().collect(Collectors.toMap(a -> a.getModulo().getId(), a -> a));
        return new SeguimientoResponse(ResumenAvance.calcular(modulos.size(), avances),
                modulos.stream().map(m -> mapear(m, porModulo.get(m.getId()))).toList());
    }

    private AvanceModuloResponse mapear(Modulo modulo, AvanceModulo avance) {
        return avance == null
                ? new AvanceModuloResponse(modulo.getId(), modulo.getNombre(), EstadoModulo.SIN_INFORMACION, null, null, null, null)
                : new AvanceModuloResponse(modulo.getId(), modulo.getNombre(), avance.getEstado(), avance.getNota(),
                        avance.getEvidencia(), avance.getNombreResponsable(), avance.getFecha());
    }

    private static ResourceNotFoundException noEncontrada(Long id) {
        return new ResourceNotFoundException("Postulación no encontrada con id: " + id);
    }
}
