package org.certificaciones.funproeibbackend.application.postulaciones.dto;

import org.certificaciones.funproeibbackend.domain.model.ResumenAvance;

import java.util.List;

public record SeguimientoResponse(ResumenAvance resumen, List<AvanceModuloResponse> modulos) {
}
