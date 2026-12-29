package org.certificaciones.funproeibbackend.application.documentos.dto;

import org.certificaciones.funproeibbackend.domain.model.enums.CategoriaDocumento;
import org.certificaciones.funproeibbackend.domain.model.enums.EstadoDocumento;
import org.certificaciones.funproeibbackend.domain.model.enums.TipoDocumento;

import java.time.LocalDate;

/** Todos los filtros son opcionales y se combinan. */
public record BuscarDocumentosRequest(String texto, Long idPrograma, CategoriaDocumento categoria, TipoDocumento formato,
                                      EstadoDocumento estado, LocalDate fechaDesde, LocalDate fechaHasta) {
}
