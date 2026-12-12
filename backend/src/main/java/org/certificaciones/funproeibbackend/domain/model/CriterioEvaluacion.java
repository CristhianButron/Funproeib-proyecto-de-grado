package org.certificaciones.funproeibbackend.domain.model;

import jakarta.persistence.*;
import lombok.*;

// Catálogo global de criterios de evaluación (no depende de programa); se desactiva en vez de eliminar para no romper el historial.
@Entity
@Table(name = "criterio_evaluacion")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CriterioEvaluacion {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_criterio")
    private Long id;

    @Column(name = "orden", nullable = false)
    private Integer orden;

    @Column(name = "nombre_criterio", nullable = false, length = 150)
    private String nombreCriterio;

    @Column(name = "descripcion", length = 500)
    private String descripcion;

    // columnDefinition con DEFAULT: evita que falle al agregar esta columna contra filas ya existentes.
    @Builder.Default
    @Column(name = "activo", nullable = false, columnDefinition = "boolean not null default true")
    private Boolean activo = true;
}
