package org.certificaciones.funproeibbackend.application.documentos.dto;

import org.certificaciones.funproeibbackend.domain.model.enums.TipoDocumento;
import lombok.Builder;
import lombok.Data;
import org.certificaciones.funproeibbackend.domain.model.enums.CategoriaDocumento;
import org.certificaciones.funproeibbackend.domain.model.enums.EstadoDocumento;

import java.time.LocalDate;
import java.util.List;

@Data
@Builder
public class DocumentoResponse {
    private Long id;
    private Long idPostulacion;
    private Long idReqDocumento;
    private String nombreReqDocumento;
    // Null = sin clasificar.
    private CategoriaDocumento categoria;
    private String rutaArchivo;
    // Nombre original (sin el prefijo UUID interno); el frontend lo usa para forzar la descarga con ese nombre.
    private String nombreArchivo;
    private TipoDocumento tipo;
    private LocalDate fechaCarga;
    private EstadoDocumento estado;
    // Lo que se pidió corregir; solo mientras está OBSERVADO.
    private String motivo;
    // El postulante todavía puede quitarlo (primera entrega sin revisar).
    private boolean puedeQuitarse;
    // De la primera a la actual.
    private List<DocumentoVersionResponse> versiones;
}
