package org.certificaciones.funproeibbackend.application.reportes.dto;

import org.certificaciones.funproeibbackend.domain.exception.BusinessException;
import org.certificaciones.funproeibbackend.domain.model.enums.AgrupacionReporte;
import org.certificaciones.funproeibbackend.domain.model.enums.CampoReporte;
import org.certificaciones.funproeibbackend.domain.model.enums.IndicadorReporte;

import java.util.HashSet;
import java.util.List;

/**
 * Qué mostrar y cómo. Con agrupaciones es un resumen (una fila por grupo, con sus indicadores);
 * sin ellas es una lista de personas con las columnas elegidas.
 */
public record ConfiguracionReporte(FiltroReporte filtro, List<CampoReporte> columnas, List<AgrupacionReporte> agrupaciones,
                                   List<IndicadorReporte> indicadores) {

    private static final int MAXIMO_AGRUPACIONES = 2;

    public ConfiguracionReporte {
        filtro = filtro == null ? FiltroReporte.NINGUNO : filtro;
        columnas = columnas == null ? List.of() : List.copyOf(columnas);
        agrupaciones = agrupaciones == null ? List.of() : List.copyOf(agrupaciones);
        indicadores = indicadores == null ? List.of() : List.copyOf(indicadores);
    }

    public boolean esResumen() {
        return !agrupaciones.isEmpty();
    }

    public void validar() {
        if (esResumen()) {
            if (agrupaciones.size() > MAXIMO_AGRUPACIONES) {
                throw new BusinessException("Se puede agrupar por " + MAXIMO_AGRUPACIONES + " datos como máximo");
            }
            if (indicadores.isEmpty()) {
                throw new BusinessException("Elige al menos un indicador para el resumen");
            }
        } else if (columnas.isEmpty()) {
            throw new BusinessException("Elige al menos una columna, o un dato por el cual agrupar");
        }
        for (List<?> lista : List.of(columnas, agrupaciones, indicadores)) {
            if (new HashSet<>(lista).size() != lista.size()) {
                throw new BusinessException("El reporte tiene un elemento repetido");
            }
        }
        if (filtro.fechaDesde() != null && filtro.fechaHasta() != null && filtro.fechaDesde().isAfter(filtro.fechaHasta())) {
            throw new BusinessException("El periodo está al revés: la fecha inicial es posterior a la final");
        }
    }

    public boolean usaPuntaje() {
        return esResumen() ? indicadores.contains(IndicadorReporte.PROMEDIO_PUNTAJE) : columnas.contains(CampoReporte.PUNTAJE);
    }
}
