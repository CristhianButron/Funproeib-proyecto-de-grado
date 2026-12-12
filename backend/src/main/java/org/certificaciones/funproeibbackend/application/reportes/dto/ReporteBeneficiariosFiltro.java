package org.certificaciones.funproeibbackend.application.reportes.dto;

import org.certificaciones.funproeibbackend.domain.model.enums.Genero;
import org.certificaciones.funproeibbackend.domain.model.enums.NivelEducativo;
import org.certificaciones.funproeibbackend.domain.model.enums.TipoPrograma;
import lombok.Data;

import java.time.LocalDate;

// No incluye "estado": el reporte siempre son ACEPTADAS en programas finalizados; fechaDesde/Hasta acotan esa fecha de fin.
@Data
public class ReporteBeneficiariosFiltro {
    private TipoPrograma tipoPrograma;
    private Long idPrograma;
    private Genero genero;
    private NivelEducativo nivelEducativo;
    private Long idPais;
    private Long idCiudad;
    private LocalDate fechaDesde;
    private LocalDate fechaHasta;
}
