package org.certificaciones.funproeibbackend.application.documentos.dto;

import org.certificaciones.funproeibbackend.domain.model.enums.CategoriaDocumento;
import org.certificaciones.funproeibbackend.domain.model.enums.EstadoDocumento;
import org.certificaciones.funproeibbackend.domain.model.enums.TipoDocumento;

import java.time.LocalDate;

/** Un resultado de la búsqueda, con los datos de su versión actual. */
public record DocumentoEncontradoResponse(Long id, String nombreDocumento, CategoriaDocumento categoria, TipoDocumento tipo,
                                          String nombreArchivo, String enlace, String emisor, LocalDate fechaEmision,
                                          LocalDate fechaCarga, int numeroVersion, EstadoDocumento estado, Long idPostulacion, Long idUsuario,
                                          String nombrePostulante, String ci, String nombrePrograma, String edicion) {
}
