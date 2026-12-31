package org.certificaciones.funproeibbackend.application.reportes.dto;

import java.util.List;

/** Lo que quien consulta puede elegir al armar un reporte. */
public record OpcionesReporte(List<Opcion> columnas, List<Opcion> agrupaciones, List<Opcion> indicadores) {

    /** @param personal dato que identifica a la persona: la pantalla lo advierte */
    public record Opcion(String clave, String titulo, boolean personal) {
    }
}
