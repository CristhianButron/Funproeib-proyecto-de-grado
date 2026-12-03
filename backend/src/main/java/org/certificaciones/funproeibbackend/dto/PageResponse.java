package org.certificaciones.funproeibbackend.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import org.springframework.data.domain.Page;

import java.util.List;

// Envoltorio genérico para listados paginados: evita exponer el Page<T> de Spring Data tal cual (trae campos internos innecesarios).
@Data
@AllArgsConstructor
public class PageResponse<T> {
    private List<T> contenido;
    private int pagina;
    private int tamano;
    private long totalElementos;
    private int totalPaginas;

    public static <T> PageResponse<T> de(Page<T> page) {
        return new PageResponse<>(page.getContent(), page.getNumber(), page.getSize(), page.getTotalElements(), page.getTotalPages());
    }
}
