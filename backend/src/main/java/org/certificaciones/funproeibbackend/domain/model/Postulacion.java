package org.certificaciones.funproeibbackend.domain.model;

import org.certificaciones.funproeibbackend.domain.model.enums.EstadoAprovechamiento;
import org.certificaciones.funproeibbackend.domain.exception.BusinessException;
import org.certificaciones.funproeibbackend.domain.model.enums.EstadoPostulacion;
import jakarta.persistence.*;
import lombok.*;
import java.time.LocalDate;

@Entity
@Table(name = "postulacion")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Postulacion {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_postulacion")
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_usuario", nullable = false)
    private Usuario usuario;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_programa", nullable = false)
    private Programa programa;

    @Column(name = "fecha_postulacion", nullable = false)
    private LocalDate fechaPostulacion;

    // Sin setter: solo cambia con cambiarEstado(), que respeta el ciclo de vida (ver EstadoPostulacion).
    @Setter(AccessLevel.NONE)
    @Enumerated(EnumType.STRING)
    @Column(name = "estado", nullable = false, length = 20)
    private EstadoPostulacion estado;

    // String y no el enum EstadoAprovechamiento: evita el CHECK constraint que Hibernate agrega con @Enumerated y que no se actualiza solo al agregar un valor nuevo; la conversión se hace en el service.
    @Setter(AccessLevel.NONE)
    @Builder.Default
    @Column(name = "estado_aprovechamiento", nullable = false, length = 20,
            columnDefinition = "varchar(20) not null default 'PENDIENTE'")
    private String estadoAprovechamiento = "PENDIENTE";

    public void cambiarEstado(EstadoPostulacion nuevo) {
        if (!estado.puedePasarA(nuevo)) {
            throw new BusinessException("Una postulación " + estado + " no puede pasar a " + nuevo);
        }
        if (estado == EstadoPostulacion.ACEPTADA && !"PENDIENTE".equals(estadoAprovechamiento)) {
            throw new BusinessException("No se puede reabrir: ya tiene registrado el aprovechamiento " + estadoAprovechamiento);
        }
        estado = nuevo;
    }

    public void registrarAprovechamiento(EstadoAprovechamiento resultado, LocalDate hoy) {
        if (estado != EstadoPostulacion.ACEPTADA) {
            throw new BusinessException("Solo se puede registrar el aprovechamiento de postulaciones ACEPTADAS");
        }
        // Aprobado/Reprobado solo tiene sentido con el programa ya terminado; Abandono puede ocurrir en cualquier momento.
        boolean esResultadoFinal = resultado == EstadoAprovechamiento.APROBADO || resultado == EstadoAprovechamiento.REPROBADO;
        if (esResultadoFinal && !programa.haFinalizado(hoy)) {
            throw new BusinessException("No se puede registrar aprobado/reprobado antes de que finalice el programa");
        }
        estadoAprovechamiento = resultado.name();
    }

    /** Un requisito o una pregunta solo puede responderse en una postulación a su mismo programa. */
    public void verificarQueEsDeSuPrograma(Programa otro) {
        if (!programa.getId().equals(otro.getId())) {
            throw new BusinessException("Esto no corresponde al programa de la postulación");
        }
    }
}
