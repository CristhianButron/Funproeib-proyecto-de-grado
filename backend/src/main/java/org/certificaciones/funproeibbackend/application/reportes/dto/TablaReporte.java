package org.certificaciones.funproeibbackend.application.reportes.dto;

import java.util.List;

/**
 * El reporte ya calculado: la pantalla y el Excel muestran exactamente esto. Cada fila tiene un valor por columna;
 * null = sin dato.
 *
 * @param totales una celda por columna en los resúmenes; null en las listas
 * @param total   beneficiarios que cumplen los filtros
 */
public record TablaReporte(List<Columna> columnas, List<List<Object>> filas, List<Object> totales, int total) {

    public enum Tipo { TEXTO, ENTERO, DECIMAL, PORCENTAJE, FECHA }

    public record Columna(String clave, String titulo, Tipo tipo) {
    }
}
