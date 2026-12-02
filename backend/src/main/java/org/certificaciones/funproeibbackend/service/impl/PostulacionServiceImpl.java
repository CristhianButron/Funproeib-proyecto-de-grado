package org.certificaciones.funproeibbackend.service.impl;

import org.certificaciones.funproeibbackend.dto.PostulacionRequest;
import org.certificaciones.funproeibbackend.dto.PostulacionResponse;
import org.certificaciones.funproeibbackend.exception.BusinessException;
import org.certificaciones.funproeibbackend.exception.ResourceNotFoundException;
import org.certificaciones.funproeibbackend.model.Postulacion;
import org.certificaciones.funproeibbackend.model.Programa;
import org.certificaciones.funproeibbackend.model.Usuario;
import org.certificaciones.funproeibbackend.model.enums.EstadoAprovechamiento;
import org.certificaciones.funproeibbackend.model.enums.EstadoPostulacion;
import org.certificaciones.funproeibbackend.model.enums.EstadoPrograma;
import org.certificaciones.funproeibbackend.model.enums.TipoPrograma;
import org.certificaciones.funproeibbackend.repository.ListaNegraRepository;
import org.certificaciones.funproeibbackend.repository.PostulacionRepository;
import org.certificaciones.funproeibbackend.repository.ProgramaRepository;
import org.certificaciones.funproeibbackend.repository.UsuarioRepository;
import org.certificaciones.funproeibbackend.security.AccesoProgramaService;
import org.certificaciones.funproeibbackend.service.PostulacionService;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

@Service
@RequiredArgsConstructor
public class PostulacionServiceImpl implements PostulacionService {

    private final PostulacionRepository postulacionRepository;
    private final UsuarioRepository usuarioRepository;
    private final ProgramaRepository programaRepository;
    private final ListaNegraRepository listaNegraRepository;
    private final AccesoProgramaService accesoPrograma;

    @Value("${app.contacto.telefono}")
    private String telefonoContacto;

    @Override
    @Transactional
    public PostulacionResponse crear(PostulacionRequest request) {
        Usuario usuario = usuarioRepository.findById(request.getIdUsuario())
                .orElseThrow(() -> new ResourceNotFoundException("Usuario no encontrado con id: " + request.getIdUsuario()));

        // Bloquea la fila del programa (SELECT ... FOR UPDATE) durante toda
        // esta transacción: si dos postulaciones al mismo programa llegan al
        // mismo tiempo, la segunda espera a que la primera termine (commit o
        // rollback) antes de poder contar cupos, en vez de contar con el
        // mismo número "viejo" y dejar pasar a ambas aunque ya no quede cupo.
        Programa programa = programaRepository.findByIdParaActualizar(request.getIdPrograma())
                .orElseThrow(() -> new ResourceNotFoundException("Programa no encontrado con id: " + request.getIdPrograma()));

        if (listaNegraRepository.existsByCiPostulanteAndActivoTrue(usuario.getCi())) {
            throw new BusinessException("El usuario está en lista negra y no puede postularse");
        }

        if (!programa.getEstado().equals(EstadoPrograma.ABIERTO)) {
            String motivo = !programa.getFechaInicio().isAfter(LocalDate.now())
                    ? "ya inició"
                    : "no está abierto para postulaciones";
            throw new BusinessException("Este programa " + motivo + ". " + mensajeContacto());
        }

        long cuposOcupados = postulacionRepository.countByProgramaIdAndEstadoNotIn(
                programa.getId(), List.of(EstadoPostulacion.RECHAZADA, EstadoPostulacion.BLOQUEADA));
        if (cuposOcupados >= programa.getCuposDisponibles()) {
            throw new BusinessException("Este programa ya no tiene cupos disponibles. " + mensajeContacto());
        }

        if (postulacionRepository.existsByUsuarioIdAndProgramaId(usuario.getId(), programa.getId())) {
            throw new BusinessException("El usuario ya tiene una postulación activa en este programa");
        }

        if (programa.getTipo() == TipoPrograma.DIPLOMADO) {
            validarSinDiplomadoPrevio(usuario);
        }

        Postulacion postulacion = Postulacion.builder()
                .usuario(usuario)
                .programa(programa)
                .fechaPostulacion(LocalDate.now())
                .estado(EstadoPostulacion.INCOMPLETA)
                .build();

        return mapToResponse(postulacionRepository.save(postulacion));
    }

    @Override
    @Transactional(readOnly = true)
    public PostulacionResponse obtenerPorId(Long id) {
        Postulacion postulacion = buscarPostulacion(id);
        accesoPrograma.verificarAcceso(postulacion.getPrograma().getId());
        return mapToResponse(postulacion);
    }

    @Override
    @Transactional(readOnly = true)
    public List<PostulacionResponse> listarPorPrograma(Long idPrograma) {
        accesoPrograma.verificarAcceso(idPrograma);
        return postulacionRepository.findByProgramaId(idPrograma).stream()
                .map(this::mapToResponse)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<PostulacionResponse> listarPorUsuario(Long idUsuario) {
        return postulacionRepository.findByUsuarioId(idUsuario).stream()
                .map(this::mapToResponse)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<PostulacionResponse> listarPorEstado(EstadoPostulacion estado) {
        // Transversal a todos los programas (la cola de pendientes por
        // calificar de Evaluaciones): se recorta a los asignados en vez de
        // rechazar de plano, porque no hay un único idPrograma que validar.
        return accesoPrograma.filtrarPorAsignacion(
                postulacionRepository.findByEstado(estado), p -> p.getPrograma().getId()
        ).stream().map(this::mapToResponse).toList();
    }

    @Override
    @Transactional
    public PostulacionResponse cambiarEstado(Long id, EstadoPostulacion nuevoEstado) {
        Postulacion postulacion = buscarPostulacion(id);
        accesoPrograma.verificarAcceso(postulacion.getPrograma().getId());
        postulacion.setEstado(nuevoEstado);
        return mapToResponse(postulacionRepository.save(postulacion));
    }

    @Override
    @Transactional
    public PostulacionResponse registrarAprovechamiento(Long id, EstadoAprovechamiento estadoAprovechamiento) {
        Postulacion postulacion = buscarPostulacion(id);
        accesoPrograma.verificarAcceso(postulacion.getPrograma().getId());

        if (postulacion.getEstado() != EstadoPostulacion.ACEPTADA) {
            throw new BusinessException("Solo se puede registrar el aprovechamiento de postulaciones ACEPTADAS");
        }

        // Aprobado/Reprobado son un resultado final, solo tiene sentido una vez
        // que el programa terminó -incluyendo el propio día de fechaFin, que
        // es parte del programa, no un día "en curso" más-. Abandono (y volver
        // a Pendiente) puede ocurrir en cualquier momento, incluso con el
        // programa todavía en curso.
        boolean esResultadoFinal = estadoAprovechamiento == EstadoAprovechamiento.APROBADO
                || estadoAprovechamiento == EstadoAprovechamiento.REPROBADO;
        if (esResultadoFinal && postulacion.getPrograma().getFechaFin().isAfter(LocalDate.now())) {
            throw new BusinessException("No se puede registrar aprobado/reprobado antes de que finalice el programa");
        }

        postulacion.setEstadoAprovechamiento(estadoAprovechamiento.name());
        return mapToResponse(postulacionRepository.save(postulacion));
    }

    private void validarSinDiplomadoPrevio(Usuario usuario) {
        List<Postulacion> diplomadosAceptados = postulacionRepository.findByUsuarioIdAndEstadoAndProgramaTipo(
                usuario.getId(), EstadoPostulacion.ACEPTADA, TipoPrograma.DIPLOMADO);

        if (diplomadosAceptados.isEmpty()) {
            return;
        }

        LocalDate hoy = LocalDate.now();
        Postulacion enCurso = diplomadosAceptados.stream()
                .filter(p -> !p.getPrograma().getFechaFin().isBefore(hoy))
                .findFirst()
                .orElse(diplomadosAceptados.get(0));

        boolean terminado = enCurso.getPrograma().getFechaFin().isBefore(hoy);
        String nombrePrograma = enCurso.getPrograma().getNombre();

        if (terminado) {
            throw new BusinessException("No es posible postular a otro diplomado: ya completaste \"" + nombrePrograma
                    + "\" (finalizó el " + enCurso.getPrograma().getFechaFin() + ")");
        } else {
            throw new BusinessException("No es posible postular a otro diplomado: ya estás cursando \""
                    + nombrePrograma + "\"");
        }
    }

    private Postulacion buscarPostulacion(Long id) {
        return postulacionRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Postulación no encontrada con id: " + id));
    }

    private String mensajeContacto() {
        return "Puedes contactarte con el equipo de FUNPROEIB ANDES al " + telefonoContacto + " para más información.";
    }

    private PostulacionResponse mapToResponse(Postulacion p) {
        return PostulacionResponse.builder()
                .id(p.getId())
                .idUsuario(p.getUsuario().getId())
                .nombrePostulante(p.getUsuario().getNombreCompleto())
                .idPrograma(p.getPrograma().getId())
                .nombrePrograma(p.getPrograma().getNombre())
                .fechaPostulacion(p.getFechaPostulacion())
                .estado(p.getEstado())
                .estadoAprovechamiento(EstadoAprovechamiento.valueOf(p.getEstadoAprovechamiento()))
                .build();
    }
}
