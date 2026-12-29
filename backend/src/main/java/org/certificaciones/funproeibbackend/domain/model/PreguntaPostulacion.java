package org.certificaciones.funproeibbackend.domain.model;

import jakarta.persistence.*;
import lombok.*;
import org.certificaciones.funproeibbackend.domain.exception.BusinessException;
import org.certificaciones.funproeibbackend.domain.model.enums.TipoRespuesta;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Entity
@Table(name = "pregunta_postulacion")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PreguntaPostulacion {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_pregunta")
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_programa", nullable = false)
    private Programa programa;

    @Column(name = "enunciado", nullable = false, length = 500)
    private String enunciado;

    @Column(name = "orden")
    @Builder.Default
    private Integer orden = 1;

    // Los valores por defecto en la base conservan las preguntas anteriores a los tipos: siguen siendo texto obligatorio.
    @Enumerated(EnumType.STRING)
    @Column(name = "tipo", nullable = false, length = 20, columnDefinition = "varchar(20) not null default 'TEXTO'")
    @Builder.Default
    private TipoRespuesta tipo = TipoRespuesta.TEXTO;

    @Column(name = "obligatoria", nullable = false, columnDefinition = "boolean not null default true")
    @Builder.Default
    private Boolean obligatoria = true;

    @ElementCollection(fetch = FetchType.LAZY)
    @CollectionTable(name = "pregunta_opcion", joinColumns = @JoinColumn(name = "id_pregunta"))
    @Column(name = "opcion", nullable = false, length = 255)
    @OrderColumn(name = "orden")
    @Builder.Default
    private List<String> opciones = new ArrayList<>();

    // Límites en el mismo formato que la respuesta: un número o una fecha AAAA-MM-DD, según el tipo.
    @Column(name = "minimo", length = 30)
    private String minimo;

    @Column(name = "maximo", length = 30)
    private String maximo;

    // Si está presente, esta pregunta solo aplica cuando aquella se respondió con valorCondicion.
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_pregunta_condicion")
    private PreguntaPostulacion condicion;

    @Column(name = "valor_condicion", length = 255)
    private String valorCondicion;

    /** Copia sin condición: quien copia todas las preguntas la enlaza después con la copia que corresponde. */
    public PreguntaPostulacion copiarPara(Programa otro) {
        return PreguntaPostulacion.builder()
                .programa(otro)
                .enunciado(enunciado)
                .orden(orden)
                .tipo(tipo)
                .obligatoria(obligatoria)
                .opciones(new ArrayList<>(opciones))
                .minimo(minimo)
                .maximo(maximo)
                .build();
    }

    /** Comprueba que la pregunta esté bien configurada antes de guardarla. */
    public void validarConfiguracion() {
        if (tipo.esSeleccion()) {
            if (opciones.size() < 2) {
                throw new BusinessException("Una pregunta de selección necesita al menos dos opciones");
            }
            if (opciones.stream().anyMatch(o -> o.isBlank() || o.contains("\n"))) {
                throw new BusinessException("Cada opción debe tener texto y ocupar una sola línea");
            }
            if (new HashSet<>(opciones).size() != opciones.size()) {
                throw new BusinessException("Hay opciones repetidas");
            }
        } else if (!opciones.isEmpty()) {
            throw new BusinessException("Solo las preguntas de selección llevan opciones");
        }

        if ((minimo != null || maximo != null) && !tipo.admiteRango()) {
            throw new BusinessException("Solo las preguntas de número o fecha admiten mínimo y máximo");
        }
        // Normalizar cada límite sin el otro: aquí se valida el límite, no una respuesta.
        minimo = minimo == null ? null : normalizarFormato(minimo);
        maximo = maximo == null ? null : normalizarFormato(maximo);
        if (minimo != null && maximo != null && comparar(minimo, maximo) > 0) {
            throw new BusinessException("El mínimo no puede ser mayor que el máximo");
        }

        if (condicion == null) {
            valorCondicion = null;
            return;
        }
        if (!condicion.getPrograma().getId().equals(programa.getId())) {
            throw new BusinessException("La pregunta de la condición debe ser del mismo programa");
        }
        if (!condicion.getTipo().puedeCondicionar()) {
            throw new BusinessException("La condición debe depender de una pregunta de sí/no o de selección única");
        }
        valorCondicion = condicion.normalizar(valorCondicion);
    }

    /**
     * Valida una respuesta y la devuelve en el formato en que se guarda: número con punto decimal, fecha AAAA-MM-DD,
     * SI/NO, la opción elegida, o una opción por línea. Es la regla que vale: la pantalla solo la anticipa.
     */
    public String normalizar(String valor) {
        String normalizado = normalizarFormato(valor);
        if (minimo != null && comparar(normalizado, minimo) < 0) {
            throw new BusinessException("La respuesta no puede ser menor que " + minimo);
        }
        if (maximo != null && comparar(normalizado, maximo) > 0) {
            throw new BusinessException("La respuesta no puede ser mayor que " + maximo);
        }
        return normalizado;
    }

    /** Si corresponde responderla, según lo ya respondido (id de pregunta → respuesta guardada). */
    public boolean aplica(Map<Long, String> respuestas) {
        return condicion == null
                || (condicion.aplica(respuestas) && valorCondicion.equals(respuestas.get(condicion.getId())));
    }

    private String normalizarFormato(String valor) {
        if (valor == null || valor.isBlank()) {
            throw new BusinessException("La respuesta no puede quedar vacía");
        }
        String limpio = valor.strip();
        return switch (tipo) {
            case TEXTO -> limpio;
            case NUMERO -> numero(limpio);
            case FECHA -> fecha(limpio);
            case BOOLEANO -> {
                if (!limpio.equals("SI") && !limpio.equals("NO")) {
                    throw new BusinessException("La respuesta debe ser SI o NO");
                }
                yield limpio;
            }
            case SELECCION_UNICA -> {
                if (!opciones.contains(limpio)) {
                    throw new BusinessException("La respuesta no es una de las opciones de la pregunta");
                }
                yield limpio;
            }
            case SELECCION_MULTIPLE -> {
                List<String> elegidas = limpio.lines().map(String::strip).toList();
                if (!opciones.containsAll(elegidas)) {
                    throw new BusinessException("Hay una respuesta que no es una de las opciones de la pregunta");
                }
                // En el orden de la pregunta y sin repetir, para que dos respuestas iguales se guarden igual.
                yield opciones.stream().filter(elegidas::contains).collect(Collectors.joining("\n"));
            }
        };
    }

    // El patrón acota el tamaño: sin él, un "1e999999999" agotaría la memoria al escribirse completo.
    private static String numero(String valor) {
        if (!valor.matches("-?\\d{1,15}([.,]\\d{1,6})?")) {
            throw new BusinessException("La respuesta debe ser un número, por ejemplo 12 o 3.5");
        }
        return new BigDecimal(valor.replace(',', '.')).stripTrailingZeros().toPlainString();
    }

    private static String fecha(String valor) {
        try {
            return LocalDate.parse(valor).toString();
        } catch (DateTimeParseException e) {
            throw new BusinessException("La respuesta debe ser una fecha válida (AAAA-MM-DD)");
        }
    }

    private int comparar(String a, String b) {
        return tipo == TipoRespuesta.NUMERO
                ? new BigDecimal(a).compareTo(new BigDecimal(b))
                : LocalDate.parse(a).compareTo(LocalDate.parse(b));
    }
}
