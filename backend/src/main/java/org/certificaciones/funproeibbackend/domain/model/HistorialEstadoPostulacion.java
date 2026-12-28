package org.certificaciones.funproeibbackend.domain.model;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

// Bitácora de cambios de estado: solo se agregan filas, nunca se editan.
@Entity
@Table(name = "historial_estado_postulacion")
@Getter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class HistorialEstadoPostulacion {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_historial")
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_postulacion", nullable = false)
    private Postulacion postulacion;

    // String y no enum por el mismo motivo que Postulacion.estadoAprovechamiento. Null en la fila de creación.
    @Column(name = "estado_anterior", length = 20)
    private String estadoAnterior;

    @Column(name = "estado_nuevo", nullable = false, length = 20)
    private String estadoNuevo;

    // Copia y no llave foránea: la bitácora debe seguir diciendo quién fue aunque esa cuenta se elimine. Null = el sistema.
    @Column(name = "id_usuario")
    private Long idUsuario;

    @Column(name = "nombre_usuario", length = 250)
    private String nombreUsuario;

    @Column(name = "motivo", length = 500)
    private String motivo;

    @Column(name = "fecha", nullable = false)
    private LocalDateTime fecha;
}
