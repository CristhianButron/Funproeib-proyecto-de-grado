package org.certificaciones.funproeibbackend.domain.model;

import org.certificaciones.funproeibbackend.domain.model.enums.CategoriaDocumento;
import org.certificaciones.funproeibbackend.domain.model.enums.EstadoDocumento;
import org.certificaciones.funproeibbackend.domain.model.enums.TipoDocumento;

import java.time.LocalDate;
import java.util.Set;

/**
 * Criterios de búsqueda; null = sin ese filtro. Las fechas son las de carga y se incluyen ambos extremos.
 * programasPermitidos limita siempre el resultado, se pida o no un programa.
 */
public record FiltroDocumentos(String texto, Long idPrograma, CategoriaDocumento categoria, TipoDocumento formato, EstadoDocumento estado,
                               LocalDate desde, LocalDate hasta, Set<Long> programasPermitidos) {
}
