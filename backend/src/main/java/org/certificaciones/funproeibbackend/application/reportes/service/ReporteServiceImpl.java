package org.certificaciones.funproeibbackend.application.reportes.service;

import org.certificaciones.funproeibbackend.application.reportes.dto.BeneficiarioReporteResponse;
import org.certificaciones.funproeibbackend.application.reportes.dto.ReporteBeneficiariosFiltro;
import org.certificaciones.funproeibbackend.application.reportes.usecase.ReporteService;
import org.certificaciones.funproeibbackend.application.port.AccesoPrograma;
import org.certificaciones.funproeibbackend.domain.model.enums.EstadoAprovechamiento;
import org.certificaciones.funproeibbackend.domain.model.Postulacion;
import org.certificaciones.funproeibbackend.domain.model.Programa;
import org.certificaciones.funproeibbackend.domain.model.Usuario;
import org.certificaciones.funproeibbackend.domain.repository.PostulacionRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.Period;
import java.util.List;

@Service
@RequiredArgsConstructor
public class ReporteServiceImpl implements ReporteService {

    private final PostulacionRepository postulacionRepository;
    private final AccesoPrograma accesoPrograma;

    @Override
    @Transactional(readOnly = true)
    public List<BeneficiarioReporteResponse> listarBeneficiarios(ReporteBeneficiariosFiltro filtro) {
        List<Postulacion> beneficiarios = postulacionRepository.buscarBeneficiarios(
                        filtro.getTipoPrograma(),
                        filtro.getIdPrograma(),
                        filtro.getGenero(),
                        filtro.getNivelEducativo(),
                        filtro.getIdPais(),
                        filtro.getIdCiudad(),
                        filtro.getFechaDesde(),
                        filtro.getFechaHasta());
        return accesoPrograma.filtrarPorAsignacion(beneficiarios, p -> p.getPrograma().getId()).stream()
                .map(this::mapToResponse)
                .toList();
    }

    private BeneficiarioReporteResponse mapToResponse(Postulacion p) {
        Usuario u = p.getUsuario();
        Programa pr = p.getPrograma();

        Integer edad = null;
        if (u.getFechaNacimiento() != null) {
            edad = Period.between(u.getFechaNacimiento(), LocalDate.now()).getYears();
        }

        return BeneficiarioReporteResponse.builder()
                .idPostulacion(p.getId())
                .idUsuario(u.getId())
                .nombreCompleto(u.getNombreCompleto())
                .ci(u.getCi())
                .correo(u.getCorreo())
                .telefono(u.getTelefono())
                .genero(u.getGenero())
                .edad(edad)
                .fechaNacimiento(u.getFechaNacimiento())
                .nivelEducativo(u.getNivelEducativo())
                .autoidentificacionEtnica(u.getAutoidentificacionEtnica())
                .pais(u.getCiudad() != null && u.getCiudad().getPais() != null ? u.getCiudad().getPais().getNombre() : null)
                .ciudad(u.getCiudad() != null ? u.getCiudad().getNombre() : null)
                .idPrograma(pr.getId())
                .nombrePrograma(pr.getNombre())
                .tipoPrograma(pr.getTipo())
                .edicion(pr.getEdicion())
                .fechaPostulacion(p.getFechaPostulacion())
                .fechaFinPrograma(pr.getFechaFin())
                .estadoAprovechamiento(EstadoAprovechamiento.valueOf(p.getEstadoAprovechamiento()))
                .build();
    }
}
