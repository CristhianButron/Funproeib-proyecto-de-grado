package org.certificaciones.funproeibbackend.application.reportes.service;

import lombok.RequiredArgsConstructor;
import org.certificaciones.funproeibbackend.application.port.PermisosActuales;
import org.certificaciones.funproeibbackend.application.port.UsuarioActual;
import org.certificaciones.funproeibbackend.application.reportes.dto.ConfiguracionReporte;
import org.certificaciones.funproeibbackend.application.reportes.dto.FiltroReporte;
import org.certificaciones.funproeibbackend.application.reportes.dto.ReporteGuardadoRequest;
import org.certificaciones.funproeibbackend.application.reportes.dto.ReporteGuardadoResponse;
import org.certificaciones.funproeibbackend.application.reportes.usecase.ReporteGuardadoService;
import org.certificaciones.funproeibbackend.domain.exception.BusinessException;
import org.certificaciones.funproeibbackend.domain.exception.ResourceNotFoundException;
import org.certificaciones.funproeibbackend.domain.model.ReporteGuardado;
import org.certificaciones.funproeibbackend.domain.model.Usuario;
import org.certificaciones.funproeibbackend.domain.repository.ReporteGuardadoRepository;
import org.certificaciones.funproeibbackend.domain.repository.UsuarioRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class ReporteGuardadoServiceImpl implements ReporteGuardadoService {

    private final ReporteGuardadoRepository reporteRepository;
    private final UsuarioRepository usuarioRepository;
    private final UsuarioActual usuarioActual;
    private final PermisosActuales permisos;

    @Override
    @Transactional(readOnly = true)
    public List<ReporteGuardadoResponse> listar() {
        return reporteRepository.findVisiblesPara(idActual()).stream().map(this::mapear).toList();
    }

    @Override
    @Transactional
    public ReporteGuardadoResponse crear(ReporteGuardadoRequest request) {
        Long idAutor = idActual();
        ReporteGuardado reporte = ReporteGuardado.builder()
                .idAutor(idAutor)
                .nombreAutor(usuarioRepository.findById(idAutor).map(Usuario::getNombreCompleto).orElse(null))
                .build();
        return guardar(reporte, request);
    }

    @Override
    @Transactional
    public ReporteGuardadoResponse actualizar(Long id, ReporteGuardadoRequest request) {
        return guardar(buscarModificable(id), request);
    }

    @Override
    @Transactional
    public void eliminar(Long id) {
        reporteRepository.delete(buscarModificable(id));
    }

    private ReporteGuardadoResponse guardar(ReporteGuardado r, ReporteGuardadoRequest request) {
        ConfiguracionReporte c = request.configuracion();
        c.validar();
        FiltroReporte f = c.filtro();
        r.setNombre(request.nombre().strip());
        r.setCompartido(request.compartido());
        r.setActualizado(LocalDateTime.now());
        r.setTipoPrograma(f.tipoPrograma());
        r.setIdPrograma(f.idPrograma());
        r.setGenero(f.genero());
        r.setNivelEducativo(f.nivelEducativo());
        r.setIdPais(f.idPais());
        r.setIdCiudad(f.idCiudad());
        r.setResultado(f.resultado());
        r.setFechaDesde(f.fechaDesde());
        r.setFechaHasta(f.fechaHasta());
        r.elegir(c.columnas(), c.agrupaciones(), c.indicadores());
        return mapear(reporteRepository.save(r));
    }

    // Uno ajeno y sin compartir responde igual que uno que no existe: no se revela que está ahí.
    private ReporteGuardado buscarModificable(Long id) {
        ReporteGuardado reporte = reporteRepository.findById(id)
                .filter(r -> r.isCompartido() || r.getIdAutor().equals(idActual()))
                .orElseThrow(() -> new ResourceNotFoundException("Reporte no encontrado con id: " + id));
        if (!puedeModificar(reporte)) {
            throw new BusinessException("Solo su autor o un administrador puede cambiar este reporte. Guárdalo con otro nombre para tener tu copia");
        }
        return reporte;
    }

    private boolean puedeModificar(ReporteGuardado reporte) {
        return reporte.getIdAutor().equals(idActual()) || permisos.esAdmin();
    }

    private Long idActual() {
        return usuarioActual.id().orElseThrow();
    }

    private ReporteGuardadoResponse mapear(ReporteGuardado r) {
        FiltroReporte filtro = new FiltroReporte(r.getTipoPrograma(), r.getIdPrograma(), r.getGenero(), r.getNivelEducativo(),
                r.getIdPais(), r.getIdCiudad(), r.getResultado(), r.getFechaDesde(), r.getFechaHasta());
        return new ReporteGuardadoResponse(r.getId(), r.getNombre(), r.isCompartido(), r.getNombreAutor(), puedeModificar(r), r.getActualizado(),
                new ConfiguracionReporte(filtro, r.columnasElegidas(), r.agrupacionesElegidas(), r.indicadoresElegidos()));
    }
}
