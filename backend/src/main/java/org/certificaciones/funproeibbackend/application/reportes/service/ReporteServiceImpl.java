package org.certificaciones.funproeibbackend.application.reportes.service;

import lombok.RequiredArgsConstructor;
import org.certificaciones.funproeibbackend.application.port.AccesoPrograma;
import org.certificaciones.funproeibbackend.application.port.PermisosActuales;
import org.certificaciones.funproeibbackend.application.reportes.dto.ConfiguracionReporte;
import org.certificaciones.funproeibbackend.application.reportes.dto.FiltroReporte;
import org.certificaciones.funproeibbackend.application.reportes.dto.OpcionesReporte;
import org.certificaciones.funproeibbackend.application.reportes.dto.OpcionesReporte.Opcion;
import org.certificaciones.funproeibbackend.application.reportes.dto.TablaReporte;
import org.certificaciones.funproeibbackend.application.reportes.usecase.ReporteService;
import org.certificaciones.funproeibbackend.domain.exception.BusinessException;
import org.certificaciones.funproeibbackend.domain.model.Postulacion;
import org.certificaciones.funproeibbackend.domain.model.enums.AgrupacionReporte;
import org.certificaciones.funproeibbackend.domain.model.enums.CampoReporte;
import org.certificaciones.funproeibbackend.domain.model.enums.IndicadorReporte;
import org.certificaciones.funproeibbackend.domain.model.enums.Permiso;
import org.certificaciones.funproeibbackend.domain.repository.EvaluacionRepository;
import org.certificaciones.funproeibbackend.domain.repository.PostulacionRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class ReporteServiceImpl implements ReporteService {

    private final PostulacionRepository postulacionRepository;
    private final EvaluacionRepository evaluacionRepository;
    private final AccesoPrograma accesoPrograma;
    private final PermisosActuales permisos;

    @Override
    public OpcionesReporte opciones() {
        boolean puntaje = puedeVerPuntaje();
        return new OpcionesReporte(
                Arrays.stream(CampoReporte.values()).filter(c -> puntaje || c != CampoReporte.PUNTAJE)
                        .map(c -> new Opcion(c.name(), c.getTitulo(), c.isPersonal())).toList(),
                Arrays.stream(AgrupacionReporte.values()).map(a -> new Opcion(a.name(), a.getTitulo(), false)).toList(),
                Arrays.stream(IndicadorReporte.values()).filter(i -> puntaje || i != IndicadorReporte.PROMEDIO_PUNTAJE)
                        .map(i -> new Opcion(i.name(), i.getTitulo(), false)).toList());
    }

    @Override
    @Transactional(readOnly = true)
    public TablaReporte generar(ConfiguracionReporte configuracion) {
        configuracion.validar();
        if (configuracion.usaPuntaje() && !puedeVerPuntaje()) {
            throw new BusinessException("Este reporte usa el puntaje de evaluación y no tienes permiso para verlo");
        }
        FiltroReporte f = configuracion.filtro();
        // Cada quien ve solo sus programas, también al abrir un reporte que otra persona compartió.
        List<Postulacion> beneficiarios = accesoPrograma.filtrarPorAsignacion(
                        postulacionRepository.buscarBeneficiarios(f.tipoPrograma(), f.idPrograma(), f.genero(), f.nivelEducativo(),
                                f.idPais(), f.idCiudad(), f.fechaDesde(), f.fechaHasta()),
                        p -> p.getPrograma().getId()).stream()
                .filter(p -> f.resultado() == null || f.resultado().name().equals(p.getEstadoAprovechamiento()))
                .toList();
        return new ConstructorReporte(configuracion, beneficiarios,
                configuracion.usaPuntaje() ? puntajes(beneficiarios) : Map.of(), LocalDate.now()).construir();
    }

    private Map<Long, BigDecimal> puntajes(List<Postulacion> beneficiarios) {
        return evaluacionRepository.findByPostulacionIdIn(beneficiarios.stream().map(Postulacion::getId).toList()).stream()
                .filter(e -> e.getPuntajeTotal() != null)
                .collect(Collectors.toMap(e -> e.getPostulacion().getId(), e -> e.getPuntajeTotal()));
    }

    private boolean puedeVerPuntaje() {
        return permisos.tiene(Permiso.EVALUACIONES_VER);
    }
}
