package org.certificaciones.funproeibbackend.domain.model;

import java.util.List;
import java.util.function.Function;

// Página de resultados, independiente del Page<T> de Spring Data.
public record Pagina<T>(List<T> contenido, int numero, int tamano, long totalElementos, int totalPaginas) {

    public <R> Pagina<R> map(Function<? super T, ? extends R> conversion) {
        List<R> convertidos = contenido.stream().<R>map(conversion).toList();
        return new Pagina<>(convertidos, numero, tamano, totalElementos, totalPaginas);
    }
}
