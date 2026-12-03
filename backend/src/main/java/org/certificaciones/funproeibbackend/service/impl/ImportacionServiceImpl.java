package org.certificaciones.funproeibbackend.service.impl;

import org.certificaciones.funproeibbackend.dto.ActualizarAprovechamientoItem;
import org.certificaciones.funproeibbackend.dto.ImportarPostulanteRequest;
import org.certificaciones.funproeibbackend.dto.ImportarProgramaRequest;
import org.certificaciones.funproeibbackend.dto.ImportarRespuestaItem;
import org.certificaciones.funproeibbackend.exception.ResourceNotFoundException;
import org.certificaciones.funproeibbackend.model.Postulacion;
import org.certificaciones.funproeibbackend.model.PreguntaPostulacion;
import org.certificaciones.funproeibbackend.model.Programa;
import org.certificaciones.funproeibbackend.model.RespuestaPostulacion;
import org.certificaciones.funproeibbackend.model.Usuario;
import org.certificaciones.funproeibbackend.model.enums.EstadoPostulacion;
import org.certificaciones.funproeibbackend.model.enums.EstadoPrograma;
import org.certificaciones.funproeibbackend.model.enums.RolUsuario;
import org.certificaciones.funproeibbackend.repository.PostulacionRepository;
import org.certificaciones.funproeibbackend.repository.PreguntaPostulacionRepository;
import org.certificaciones.funproeibbackend.repository.ProgramaRepository;
import org.certificaciones.funproeibbackend.repository.RespuestaPostulacionRepository;
import org.certificaciones.funproeibbackend.repository.UsuarioRepository;
import org.certificaciones.funproeibbackend.service.ImportacionService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

// Carga por lotes de postulantes ya resueltos en la vida real (ver ImportarPostulanteRequest); jamás usa EmailService.
@Service
@RequiredArgsConstructor
public class ImportacionServiceImpl implements ImportacionService {

    private final UsuarioRepository usuarioRepository;
    private final ProgramaRepository programaRepository;
    private final PostulacionRepository postulacionRepository;
    private final PreguntaPostulacionRepository preguntaRepository;
    private final RespuestaPostulacionRepository respuestaRepository;
    private final PasswordEncoder passwordEncoder;

    @Override
    @Transactional
    public Long crearProgramaHistorico(ImportarProgramaRequest request) {
        Programa programa = Programa.builder()
                .nombre(request.getNombre())
                .tipo(request.getTipo())
                .edicion(request.getEdicion())
                .fechaInicio(request.getFechaInicio())
                .fechaFin(request.getFechaFin())
                .cuposDisponibles(request.getCuposDisponibles())
                .estado(EstadoPrograma.CERRADO)
                .descripcion(request.getDescripcion())
                .modulos(request.getModulos() != null ? new ArrayList<>(request.getModulos()) : new ArrayList<>())
                .build();
        return programaRepository.save(programa).getId();
    }

    @Override
    @Transactional
    public int importarPostulantes(List<ImportarPostulanteRequest> items) {
        Map<Long, Programa> programasCache = new HashMap<>();
        Map<String, PreguntaPostulacion> preguntasCache = new HashMap<>();
        int importados = 0;

        for (ImportarPostulanteRequest item : items) {
            Programa programa = programasCache.computeIfAbsent(item.getIdPrograma(), id ->
                    programaRepository.findById(id)
                            .orElseThrow(() -> new ResourceNotFoundException("Programa no encontrado: " + id)));

            Usuario usuario = usuarioRepository.findByCorreo(item.getCorreo())
                    .orElseGet(() -> usuarioRepository.save(nuevoPostulante(item)));

            EstadoPostulacion estado = item.getEstado() != null ? item.getEstado() : EstadoPostulacion.ACEPTADA;
            String aprovechamiento = item.getEstadoAprovechamiento() != null
                    ? item.getEstadoAprovechamiento()
                    : (estado == EstadoPostulacion.ACEPTADA ? "APROBADO" : "PENDIENTE");

            Postulacion postulacion = postulacionRepository.save(Postulacion.builder()
                    .usuario(usuario)
                    .programa(programa)
                    .fechaPostulacion(item.getFechaPostulacion())
                    .estado(estado)
                    .estadoAprovechamiento(aprovechamiento)
                    .build());

            for (ImportarRespuestaItem respuesta : item.getRespuestas() == null ? List.<ImportarRespuestaItem>of() : item.getRespuestas()) {
                String clave = programa.getId() + "|" + respuesta.getEnunciado();
                PreguntaPostulacion pregunta = preguntasCache.computeIfAbsent(clave, k ->
                        preguntaRepository.findByProgramaIdAndEnunciado(programa.getId(), respuesta.getEnunciado())
                                .orElseGet(() -> preguntaRepository.save(PreguntaPostulacion.builder()
                                        .programa(programa)
                                        .enunciado(respuesta.getEnunciado())
                                        .orden(preguntasCache.size() + 1)
                                        .build())));

                respuestaRepository.save(RespuestaPostulacion.builder()
                        .postulacion(postulacion)
                        .pregunta(pregunta)
                        .respuesta(respuesta.getTexto())
                        .build());
            }

            importados++;
        }

        return importados;
    }

    @Override
    @Transactional
    public int actualizarAprovechamiento(List<ActualizarAprovechamientoItem> items) {
        int actualizados = 0;
        for (ActualizarAprovechamientoItem item : items) {
            Usuario usuario = usuarioRepository.findByCorreo(item.getCorreo()).orElse(null);
            if (usuario == null) {
                continue;
            }
            Postulacion postulacion = postulacionRepository
                    .findByUsuarioIdAndProgramaId(usuario.getId(), item.getIdPrograma())
                    .orElse(null);
            if (postulacion == null) {
                continue;
            }
            postulacion.setEstadoAprovechamiento(item.getEstadoAprovechamiento());
            postulacionRepository.save(postulacion);
            actualizados++;
        }
        return actualizados;
    }

    private Usuario nuevoPostulante(ImportarPostulanteRequest item) {
        String ci;
        do {
            ci = "IMP-" + UUID.randomUUID().toString().substring(0, 12).toUpperCase();
        } while (usuarioRepository.existsByCi(ci));

        return Usuario.builder()
                .nombre(item.getNombre())
                .apellidoPaterno(item.getApellidoPaterno())
                .apellidoMaterno(item.getApellidoMaterno())
                .correo(item.getCorreo())
                .contrasenaHash(passwordEncoder.encode(UUID.randomUUID().toString()))
                .ci(ci)
                .rol(RolUsuario.POSTULANTE)
                .fechaRegistro(LocalDate.now())
                .activo(true)
                .emailVerificado(true)
                .identidadVerificada(true)
                .genero(item.getGenero())
                .fechaNacimiento(item.getFechaNacimiento())
                .autoidentificacionEtnica(item.getAutoidentificacionEtnica())
                .telefono(item.getTelefono())
                .build();
    }
}
