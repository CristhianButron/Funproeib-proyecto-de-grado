package org.certificaciones.funproeibbackend.application.postulaciones.service;

import org.certificaciones.funproeibbackend.application.port.EmailService;
import org.certificaciones.funproeibbackend.application.postulaciones.dto.HistorialEstadoResponse;
import org.certificaciones.funproeibbackend.application.postulaciones.dto.PostulacionRequest;
import org.certificaciones.funproeibbackend.application.postulaciones.dto.PostulacionResponse;
import org.certificaciones.funproeibbackend.application.postulaciones.usecase.PostulacionCompletitudService;
import org.certificaciones.funproeibbackend.application.postulaciones.usecase.PostulacionService;
import org.certificaciones.funproeibbackend.domain.model.HistorialEstadoPostulacion;
import org.certificaciones.funproeibbackend.domain.repository.HistorialEstadoPostulacionRepository;
import org.certificaciones.funproeibbackend.domain.repository.EvaluacionRepository;
import org.certificaciones.funproeibbackend.domain.exception.BusinessException;
import org.certificaciones.funproeibbackend.domain.exception.ResourceNotFoundException;
import org.certificaciones.funproeibbackend.domain.model.Postulacion;
import org.certificaciones.funproeibbackend.domain.model.Programa;
import org.certificaciones.funproeibbackend.domain.model.Usuario;
import org.certificaciones.funproeibbackend.domain.model.enums.EstadoAprovechamiento;
import org.certificaciones.funproeibbackend.domain.model.enums.EstadoPostulacion;
import org.certificaciones.funproeibbackend.domain.model.enums.EstadoPrograma;
import org.certificaciones.funproeibbackend.domain.model.enums.TipoPrograma;
import org.certificaciones.funproeibbackend.domain.repository.ListaNegraRepository;
import org.certificaciones.funproeibbackend.domain.repository.PostulacionRepository;
import org.certificaciones.funproeibbackend.domain.repository.ProgramaRepository;
import org.certificaciones.funproeibbackend.domain.repository.UsuarioRepository;
import org.certificaciones.funproeibbackend.application.port.AccesoPrograma;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.Arrays;
import java.util.List;

@Service
@RequiredArgsConstructor
public class PostulacionServiceImpl implements PostulacionService {

    private static final int MOTIVO_MAXIMO = 500;

    private final PostulacionRepository postulacionRepository;
    private final UsuarioRepository usuarioRepository;
    private final ProgramaRepository programaRepository;
    private final ListaNegraRepository listaNegraRepository;
    private final AccesoPrograma accesoPrograma;
    private final EvaluacionRepository evaluacionRepository;
    private final HistorialEstadoPostulacionRepository historialRepository;
    private final TransicionPostulacionService transiciones;
    private final PostulacionCompletitudService completitudService;
    private final EmailService emailService;

    @Value("${app.contacto.telefono}")
    private String telefonoContacto;

    @Override
    @Transactional
    public PostulacionResponse crear(PostulacionRequest request) {
        Usuario usuario = usuarioRepository.findById(request.getIdUsuario())
                .orElseThrow(() -> new ResourceNotFoundException("Usuario no encontrado con id: " + request.getIdUsuario()));

        // Bloquea la fila del programa: dos postulaciones simultáneas no cuentan cupos con el mismo número viejo.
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

        if (!hayCupo(programa)) {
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

        Postulacion creada = transiciones.registrarCreacion(postulacion);
        // Un programa sin requisitos ni preguntas no tiene nada que completar: pasa directo a PENDIENTE.
        completitudService.revisar(creada.getId());
        return mapToResponse(creada);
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
        // Recorta a los programas asignados si quien consulta es un evaluador restringido.
        return accesoPrograma.filtrarPorAsignacion(
                        postulacionRepository.findByUsuarioId(idUsuario), p -> p.getPrograma().getId()).stream()
                .map(this::mapToResponse)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<PostulacionResponse> listarPorEstado(EstadoPostulacion estado) {
        // Transversal a todos los programas: se recorta a los asignados en vez de rechazar, no hay un único idPrograma que validar.
        return accesoPrograma.filtrarPorAsignacion(
                postulacionRepository.findByEstado(estado), p -> p.getPrograma().getId()
        ).stream().map(this::mapToResponse).toList();
    }

    @Override
    @Transactional
    public PostulacionResponse cambiarEstado(Long id, EstadoPostulacion nuevoEstado, String motivo) {
        Postulacion postulacion = postulacionRepository.findByIdParaActualizar(id)
                .orElseThrow(() -> new ResourceNotFoundException("Postulación no encontrada con id: " + id));
        accesoPrograma.verificarAcceso(postulacion.getPrograma().getId());

        if (motivo != null && motivo.length() > MOTIVO_MAXIMO) {
            throw new BusinessException("El motivo no puede superar los " + MOTIVO_MAXIMO + " caracteres");
        }
        if (!postulacion.getEstado().decisionesPosibles().contains(nuevoEstado)) {
            throw new BusinessException("No se puede pasar una postulación " + postulacion.getEstado() + " a " + nuevoEstado
                    + ". Desde ese estado solo se puede pasar a: " + postulacion.getEstado().decisionesPosibles());
        }
        boolean reabre = nuevoEstado == EstadoPostulacion.EVALUADA || nuevoEstado == EstadoPostulacion.INCOMPLETA;
        if (reabre) {
            validarReapertura(postulacion, nuevoEstado);
        }

        transiciones.aplicar(postulacion, nuevoEstado, motivo == null || motivo.isBlank() ? null : motivo.strip());
        if (nuevoEstado == EstadoPostulacion.INCOMPLETA) {
            // Si ya tenía todo cargado vuelve sola a PENDIENTE, en vez de quedar INCOMPLETA para siempre.
            completitudService.revisar(id);
        }
        if (nuevoEstado.esDecisionFinal()) {
            Usuario postulante = postulacion.getUsuario();
            emailService.enviarDecisionPostulacion(postulante.getCorreo(), postulante.getNombre(),
                    postulacion.getPrograma().getNombre(), nuevoEstado == EstadoPostulacion.ACEPTADA);
        }
        return mapToResponse(postulacion);
    }

    // Reabrir devuelve la postulación al punto en que estaba, sin saltarse la evaluación, la lista negra ni el cupo.
    private void validarReapertura(Postulacion postulacion, EstadoPostulacion destino) {
        boolean evaluada = evaluacionRepository.existsByPostulacionId(postulacion.getId());
        if (destino == EstadoPostulacion.EVALUADA && !evaluada) {
            throw new BusinessException("No tiene una evaluación registrada: solo puede reabrirse como INCOMPLETA");
        }
        if (destino == EstadoPostulacion.INCOMPLETA && evaluada) {
            throw new BusinessException("Ya tiene una evaluación registrada: solo puede reabrirse como EVALUADA");
        }
        if (postulacion.getEstado().ocupaCupo()) {
            return;
        }
        if (listaNegraRepository.existsByCiPostulanteAndActivoTrue(postulacion.getUsuario().getCi())) {
            throw new BusinessException("El postulante sigue en la lista negra: no se puede reabrir su postulación");
        }
        Programa programa = programaRepository.findByIdParaActualizar(postulacion.getPrograma().getId()).orElseThrow();
        if (!hayCupo(programa)) {
            throw new BusinessException("No se puede reabrir: el programa ya no tiene cupos disponibles");
        }
    }

    private boolean hayCupo(Programa programa) {
        List<EstadoPostulacion> sinCupo = Arrays.stream(EstadoPostulacion.values()).filter(e -> !e.ocupaCupo()).toList();
        return postulacionRepository.countByProgramaIdAndEstadoNotIn(programa.getId(), sinCupo) < programa.getCuposDisponibles();
    }

    @Override
    @Transactional(readOnly = true)
    public List<HistorialEstadoResponse> listarHistorial(Long id) {
        accesoPrograma.verificarAcceso(buscarPostulacion(id).getPrograma().getId());
        return historialRepository.findByPostulacionIdOrderByIdAsc(id).stream().map(this::mapHistorial).toList();
    }

    private HistorialEstadoResponse mapHistorial(HistorialEstadoPostulacion h) {
        return HistorialEstadoResponse.builder()
                .estadoAnterior(h.getEstadoAnterior() == null ? null : EstadoPostulacion.valueOf(h.getEstadoAnterior()))
                .estadoNuevo(EstadoPostulacion.valueOf(h.getEstadoNuevo()))
                .nombreUsuario(h.getNombreUsuario())
                .motivo(h.getMotivo())
                .fecha(h.getFecha())
                .build();
    }

    @Override
    @Transactional
    public PostulacionResponse registrarAprovechamiento(Long id, EstadoAprovechamiento estadoAprovechamiento) {
        Postulacion postulacion = buscarPostulacion(id);
        accesoPrograma.verificarAcceso(postulacion.getPrograma().getId());

        postulacion.registrarAprovechamiento(estadoAprovechamiento, LocalDate.now());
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
                .decisionesPosibles(p.getEstado().decisionesPosibles())
                .estadoAprovechamiento(EstadoAprovechamiento.valueOf(p.getEstadoAprovechamiento()))
                .build();
    }
}
