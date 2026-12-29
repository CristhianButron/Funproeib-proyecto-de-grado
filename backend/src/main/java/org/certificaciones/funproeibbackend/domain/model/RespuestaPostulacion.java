package org.certificaciones.funproeibbackend.domain.model;

import jakarta.persistence.*;
import lombok.*;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Entity
@Table(name = "respuesta_postulacion",
       uniqueConstraints = @UniqueConstraint(columnNames = {"id_postulacion", "id_pregunta"}))
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class RespuestaPostulacion {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_respuesta")
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_postulacion", nullable = false)
    private Postulacion postulacion;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_pregunta", nullable = false)
    private PreguntaPostulacion pregunta;

    @Column(name = "respuesta", columnDefinition = "TEXT")
    private String respuesta;

    /** Id de pregunta → respuesta, sin las vacías: lo que necesita PreguntaPostulacion.aplica(). */
    public static Map<Long, String> porPregunta(List<RespuestaPostulacion> respuestas) {
        return respuestas.stream()
                .filter(r -> r.getRespuesta() != null && !r.getRespuesta().isBlank())
                .collect(Collectors.toMap(r -> r.getPregunta().getId(), RespuestaPostulacion::getRespuesta));
    }
}
