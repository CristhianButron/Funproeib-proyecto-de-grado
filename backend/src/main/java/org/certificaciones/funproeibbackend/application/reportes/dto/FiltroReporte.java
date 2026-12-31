package org.certificaciones.funproeibbackend.application.reportes.dto;

import org.certificaciones.funproeibbackend.domain.model.enums.EstadoAprovechamiento;
import org.certificaciones.funproeibbackend.domain.model.enums.Genero;
import org.certificaciones.funproeibbackend.domain.model.enums.NivelEducativo;
import org.certificaciones.funproeibbackend.domain.model.enums.TipoPrograma;

import java.time.LocalDate;

// Null = sin filtrar. El reporte siempre son ACEPTADAS en programas finalizados; fechaDesde/Hasta acotan esa fecha de fin.
public record FiltroReporte(TipoPrograma tipoPrograma, Long idPrograma, Genero genero, NivelEducativo nivelEducativo, Long idPais,
                            Long idCiudad, EstadoAprovechamiento resultado, LocalDate fechaDesde, LocalDate fechaHasta) {

    public static final FiltroReporte NINGUNO = new FiltroReporte(null, null, null, null, null, null, null, null, null);
}
