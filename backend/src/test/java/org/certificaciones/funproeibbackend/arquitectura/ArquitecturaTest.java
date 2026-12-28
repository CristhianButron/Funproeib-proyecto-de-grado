package org.certificaciones.funproeibbackend.arquitectura;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import static org.assertj.core.api.Assertions.assertThat;

/**
 * Regla de dependencia de Clean Architecture: las capas externas conocen a las internas, nunca al revés.
 *   presentation / infrastructure  ->  application  ->  domain
 * Concesión deliberada: las entidades del dominio llevan anotaciones de jakarta.persistence, y los casos de uso
 * usan @Service, @Transactional, @Value y slf4j; ningún otro tipo de Spring entra en esas capas.
 */
@DisplayName("Arquitectura - regla de dependencia entre capas")
class ArquitecturaTest {

    private static final String BASE = "org.certificaciones.funproeibbackend.";
    private static final Path FUENTES = Path.of("src/main/java", BASE.split("\\."));
    // Cualquier nombre calificado, no solo los import: también cubre usos sin importar.
    private static final Pattern REFERENCIA = Pattern.compile("\\b(?:org|com|io|jakarta|javax)\\.[a-z][\\w.]*");

    @Test
    @DisplayName("domain no depende de otras capas ni de Spring")
    void dominio() {
        assertThat(violaciones("domain", List.of(BASE + "domain.", "jakarta.persistence."))).isEmpty();
    }

    @Test
    @DisplayName("application solo depende de domain y de sus propios puertos")
    void aplicacion() {
        assertThat(violaciones("application", List.of(BASE + "domain.", BASE + "application.", "jakarta.validation.",
                "org.springframework.stereotype.Service", "org.springframework.transaction.annotation.Transactional",
                "org.springframework.beans.factory.annotation.Value", "org.slf4j."))).isEmpty();
    }

    @Test
    @DisplayName("presentation no conoce infrastructure, ni infrastructure conoce presentation")
    void capasExternas() {
        assertThat(referencias("presentation")).noneMatch(r -> r.contains(BASE + "infrastructure."));
        assertThat(referencias("infrastructure")).noneMatch(r -> r.contains(BASE + "presentation."));
    }

    private List<String> violaciones(String capa, List<String> permitidos) {
        return referencias(capa).stream()
                .filter(r -> permitidos.stream().noneMatch(p -> r.substring(r.indexOf(" -> ") + 4).startsWith(p)))
                .toList();
    }

    private List<String> referencias(String capa) {
        try (Stream<Path> archivos = Files.walk(FUENTES.resolve(capa))) {
            List<String> encontradas = new ArrayList<>();
            for (Path archivo : archivos.filter(a -> a.toString().endsWith(".java")).toList()) {
                String codigo = Files.readString(archivo)
                        .replaceAll("(?m)^package .*$", "")
                        .replaceAll("(?s)/\\*.*?\\*/|//[^\\n]*", "")
                        .replaceAll("\"[^\"\\n]*\"", "\"\"");
                Matcher m = REFERENCIA.matcher(codigo);
                while (m.find()) {
                    encontradas.add(archivo.getFileName() + " -> " + m.group());
                }
            }
            assertThat(encontradas).as("referencias leídas en " + capa).isNotEmpty();
            return encontradas;
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
