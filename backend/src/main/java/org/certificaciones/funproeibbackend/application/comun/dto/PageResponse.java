package org.certificaciones.funproeibbackend.application.comun.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import org.certificaciones.funproeibbackend.domain.model.Pagina;

import java.util.List;

// Envoltorio genérico para listados paginados: es el contrato JSON que consume el frontend.
@Data
@AllArgsConstructor
public class PageResponse<T> {
    private List<T> contenido;
    private int pagina;
    private int tamano;
    private long totalElementos;
    private int totalPaginas;

    public static <T> PageResponse<T> de(Pagina<T> pagina) {
        return new PageResponse<>(pagina.contenido(), pagina.numero(), pagina.tamano(), pagina.totalElementos(), pagina.totalPaginas());
    }
}
