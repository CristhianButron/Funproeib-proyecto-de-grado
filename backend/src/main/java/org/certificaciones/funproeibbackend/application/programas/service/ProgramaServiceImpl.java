package org.certificaciones.funproeibbackend.application.programas.service;

import org.certificaciones.funproeibbackend.application.programas.dto.ModuloDto;
import org.certificaciones.funproeibbackend.application.programas.dto.NuevaEdicionRequest;
import org.certificaciones.funproeibbackend.application.programas.dto.ProgramaRequest;
import org.certificaciones.funproeibbackend.application.programas.dto.ProgramaResponse;
import org.certificaciones.funproeibbackend.application.programas.usecase.ProgramaService;
import org.certificaciones.funproeibbackend.domain.exception.BusinessException;
import org.certificaciones.funproeibbackend.domain.exception.ResourceNotFoundException;
import org.certificaciones.funproeibbackend.domain.model.Modulo;
import org.certificaciones.funproeibbackend.domain.model.PreguntaPostulacion;
import org.certificaciones.funproeibbackend.domain.model.Programa;
import org.certificaciones.funproeibbackend.domain.model.enums.EstadoPostulacion;
import org.certificaciones.funproeibbackend.domain.model.enums.EstadoPrograma;
import org.certificaciones.funproeibbackend.domain.repository.AvanceModuloRepository;
import org.certificaciones.funproeibbackend.domain.repository.PostulacionRepository;
import org.certificaciones.funproeibbackend.domain.repository.PreguntaPostulacionRepository;
import org.certificaciones.funproeibbackend.domain.repository.ProgramaRepository;
import org.certificaciones.funproeibbackend.domain.repository.ReqDocumentoRepository;
import org.certificaciones.funproeibbackend.application.port.AccesoPrograma;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class ProgramaServiceImpl implements ProgramaService {

    private static final Logger log = LoggerFactory.getLogger(ProgramaServiceImpl.class);

    private final ProgramaRepository programaRepository;
    private final PostulacionRepository postulacionRepository;
    private final ReqDocumentoRepository reqDocumentoRepository;
    private final PreguntaPostulacionRepository preguntaRepository;
    private final AvanceModuloRepository avanceModuloRepository;
    private final AccesoPrograma accesoPrograma;

    @Override
    @Transactional
    public ProgramaResponse crear(ProgramaRequest request) {
        validarFechas(request.getFechaInicio(), request.getFechaFin(),
                "La fecha de fin no puede ser anterior a hoy: no tiene sentido crear un programa que ya terminó");

        Programa programa = Programa.builder()
                .nombre(request.getNombre())
                .tipo(request.getTipo())
                .edicion(request.getEdicion())
                .fechaInicio(request.getFechaInicio())
                .fechaFin(request.getFechaFin())
                .cuposDisponibles(request.getCuposDisponibles())
                .estado(EstadoPrograma.BORRADOR) // todo programa nace en borrador
                .descripcion(request.getDescripcion())
                .build();
        actualizarModulos(programa, request.getModulos());

        return mapToResponse(programaRepository.save(programa));
    }

    // Todo en una transacción: si algo falla no queda una edición a medio copiar.
    @Override
    @Transactional
    public ProgramaResponse crearNuevaEdicion(Long idOrigen, NuevaEdicionRequest request) {
        Programa origen = buscarPrograma(idOrigen);
        accesoPrograma.verificarAcceso(idOrigen);
        validarFechas(request.getFechaInicio(), request.getFechaFin(), "La fecha de fin no puede ser anterior a hoy");
        String edicion = request.getEdicion().strip();
        validarEdicionLibre(origen.getNombre(), edicion);

        Programa copia = programaRepository.save(origen.nuevaEdicion(
                edicion, request.getFechaInicio(), request.getFechaFin(), request.getCuposDisponibles()));
        reqDocumentoRepository.findByProgramaId(idOrigen)
                .forEach(requisito -> reqDocumentoRepository.save(requisito.copiarPara(copia)));
        copiarPreguntas(idOrigen, copia);

        return mapToResponse(copia);
    }

    // Primero todas las preguntas y luego sus condiciones, que deben apuntar a las copias y no a las originales.
    private void copiarPreguntas(Long idOrigen, Programa copia) {
        List<PreguntaPostulacion> originales = preguntaRepository.findByProgramaIdOrderByOrdenAsc(idOrigen);
        Map<Long, PreguntaPostulacion> copias = new HashMap<>();
        originales.forEach(p -> copias.put(p.getId(), preguntaRepository.save(p.copiarPara(copia))));
        for (PreguntaPostulacion original : originales) {
            if (original.getCondicion() != null) {
                PreguntaPostulacion copiada = copias.get(original.getId());
                copiada.setCondicion(copias.get(original.getCondicion().getId()));
                copiada.setValorCondicion(original.getValorCondicion());
                preguntaRepository.save(copiada);
            }
        }
    }

    private void validarEdicionLibre(String nombre, String edicion) {
        boolean ocupada = programaRepository.findByNombreContainingIgnoreCase(nombre).stream()
                .anyMatch(p -> p.getNombre().equalsIgnoreCase(nombre) && edicion.equalsIgnoreCase(p.getEdicion()));
        if (ocupada) {
            throw new BusinessException("Ya existe la edición " + edicion + " de este programa");
        }
    }

    @Override
    @Transactional(readOnly = true)
    public ProgramaResponse obtenerPorId(Long id) {
        return mapToResponse(buscarPrograma(id));
    }

    @Override
    @Transactional(readOnly = true)
    public List<ProgramaResponse> listarTodos() {
        // Recorta a los programas asignados si el evaluador está restringido (ver AccesoProgramaService); este endpoint es público.
        List<Programa> programas = accesoPrograma.filtrarPorAsignacion(programaRepository.findAll(), Programa::getId);
        if (programas.isEmpty()) {
            return List.of();
        }

        // Una consulta agrupada por conteo (en vez de 2 por programa) evita el N+1.
        List<Long> ids = programas.stream().map(Programa::getId).toList();
        Map<Long, Long> totalPostulantes = agruparPorPrograma(postulacionRepository.contarPorPrograma(ids));
        Map<Long, Long> totalBeneficiarios = agruparPorPrograma(
                postulacionRepository.contarPorProgramaYEstado(ids, EstadoPostulacion.ACEPTADA));

        return programas.stream()
                .map(p -> mapToResponse(p,
                        totalPostulantes.getOrDefault(p.getId(), 0L),
                        totalBeneficiarios.getOrDefault(p.getId(), 0L)))
                .toList();
    }

    private Map<Long, Long> agruparPorPrograma(List<Object[]> filas) {
        return filas.stream().collect(Collectors.toMap(fila -> (Long) fila[0], fila -> (Long) fila[1]));
    }

    @Override
    @Transactional
    public ProgramaResponse actualizar(Long id, ProgramaRequest request) {
        Programa programa = buscarPrograma(id);
        accesoPrograma.verificarAcceso(id);

        validarFechas(request.getFechaInicio(), request.getFechaFin(), "La fecha de fin no puede ser anterior a hoy");

        programa.setNombre(request.getNombre());
        programa.setTipo(request.getTipo());
        programa.setEdicion(request.getEdicion());
        programa.setFechaInicio(request.getFechaInicio());
        programa.setFechaFin(request.getFechaFin());
        programa.setCuposDisponibles(request.getCuposDisponibles());
        programa.setDescripcion(request.getDescripcion());
        actualizarModulos(programa, request.getModulos());

        return mapToResponse(programaRepository.save(programa));
    }

    @Override
    @Transactional
    public ProgramaResponse cambiarEstado(Long id, String nuevoEstado) {
        Programa programa = buscarPrograma(id);
        accesoPrograma.verificarAcceso(id);
        EstadoPrograma estado;
        try {
            estado = EstadoPrograma.valueOf(nuevoEstado.toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new BusinessException("Estado no válido: " + nuevoEstado);
        }
        // Bloquea en el momento; el cierre automático nocturno (ProgramaEstadoScheduler) recién lo agarraría al otro día.
        if ((estado == EstadoPrograma.ABIERTO || estado == EstadoPrograma.ACTIVO)
                && programa.getFechaFin().isBefore(LocalDate.now())) {
            throw new BusinessException("No se puede abrir/activar un programa cuya fecha de fin ya pasó");
        }
        programa.setEstado(estado);
        return mapToResponse(programaRepository.save(programa));
    }

    @Override
    @Transactional
    public int cerrarProgramasFinalizados() {
        List<Programa> vencidos = programaRepository.findByFechaFinBeforeAndEstadoNot(LocalDate.now(), EstadoPrograma.CERRADO);
        vencidos.forEach(p -> p.setEstado(EstadoPrograma.CERRADO));
        programaRepository.saveAll(vencidos);
        if (!vencidos.isEmpty()) {
            log.info("Cierre automático: {} programa(s) marcados como CERRADO por fecha de fin vencida", vencidos.size());
        }
        return vencidos.size();
    }

    // Deja la lista como se pidió, reutilizando los módulos que ya existen para no perder el avance registrado en ellos.
    private void actualizarModulos(Programa programa, List<ModuloDto> pedidos) {
        Map<Long, Modulo> sobrantes = new HashMap<>();
        programa.getModulos().forEach(m -> sobrantes.put(m.getId(), m));

        int orden = 0;
        for (ModuloDto pedido : pedidos == null ? List.<ModuloDto>of() : pedidos) {
            Modulo modulo;
            if (pedido.id() == null) {
                programa.agregarModulo(pedido.nombre());
                modulo = programa.getModulos().get(programa.getModulos().size() - 1);
            } else {
                modulo = sobrantes.remove(pedido.id());
                if (modulo == null) {
                    throw new BusinessException("Hay un módulo repetido o que no es de este programa");
                }
            }
            modulo.setNombre(pedido.nombre().strip());
            modulo.setOrden(orden++);
        }

        if (!sobrantes.isEmpty()) {
            if (avanceModuloRepository.existsByModuloIdIn(List.copyOf(sobrantes.keySet()))) {
                throw new BusinessException("No se puede quitar un módulo que ya tiene avance registrado de beneficiarios");
            }
            programa.getModulos().removeAll(sobrantes.values());
        }
        programa.getModulos().sort(Comparator.comparing(Modulo::getOrden));
    }

    private Programa buscarPrograma(Long id) {
        return programaRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Programa no encontrado con id: " + id));
    }

    private void validarFechas(LocalDate fechaInicio, LocalDate fechaFin, String mensajeFechaFinPasada) {
        if (fechaFin.isBefore(fechaInicio)) {
            throw new BusinessException("La fecha de fin no puede ser anterior a la fecha de inicio");
        }
        if (fechaFin.isBefore(LocalDate.now())) {
            throw new BusinessException(mensajeFechaFinPasada);
        }
    }

    private ProgramaResponse mapToResponse(Programa programa) {
        return mapToResponse(programa,
                postulacionRepository.countByProgramaId(programa.getId()),
                postulacionRepository.countByProgramaIdAndEstado(programa.getId(), EstadoPostulacion.ACEPTADA));
    }

    private ProgramaResponse mapToResponse(Programa programa, long totalPostulantes, long totalBeneficiarios) {
        return ProgramaResponse.builder()
                .id(programa.getId())
                .nombre(programa.getNombre())
                .tipo(programa.getTipo())
                .edicion(programa.getEdicion())
                .fechaInicio(programa.getFechaInicio())
                .fechaFin(programa.getFechaFin())
                .cuposDisponibles(programa.getCuposDisponibles())
                .estado(programa.getEstado())
                .descripcion(programa.getDescripcion())
                .modulos(programa.getModulos().stream().map(m -> new ModuloDto(m.getId(), m.getNombre())).toList())
                .idProgramaOrigen(programa.getOrigen() == null ? null : programa.getOrigen().getId())
                .edicionOrigen(programa.getOrigen() == null ? null : programa.getOrigen().getEdicion())
                .totalPostulantes(totalPostulantes)
                .totalBeneficiarios(totalBeneficiarios)
                .build();
    }
}