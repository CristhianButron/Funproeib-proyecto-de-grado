package org.certificaciones.funproeibbackend.domain.model;

import jakarta.persistence.*;
import lombok.*;
import org.certificaciones.funproeibbackend.domain.model.enums.DecisionIdentidad;

import java.time.LocalDateTime;

// Cuánto tardó una revisión de identidad, para comparar con y sin lectura automática. No dice de quién era el carnet.
@Entity
@Table(name = "tiempo_revision")
@Getter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class TiempoRevision {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_tiempo_revision")
    private Long id;

    @Column(name = "fecha", nullable = false)
    private LocalDateTime fecha;

    @Column(name = "segundos", nullable = false)
    private int segundos;

    // Si la comparación estaba a la vista al decidir.
    @Column(name = "con_ocr", nullable = false)
    private boolean conOcr;

    @Enumerated(EnumType.STRING)
    @Column(name = "decision", nullable = false, length = 20, columnDefinition = "varchar(20) not null")
    private DecisionIdentidad decision;
}
