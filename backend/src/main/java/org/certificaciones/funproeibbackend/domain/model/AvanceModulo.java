package org.certificaciones.funproeibbackend.domain.model;

import jakarta.persistence.*;
import lombok.*;
import org.certificaciones.funproeibbackend.domain.exception.BusinessException;
import org.certificaciones.funproeibbackend.domain.model.enums.EstadoModulo;
import org.certificaciones.funproeibbackend.domain.model.enums.EstadoPostulacion;

import java.math.BigDecimal;
import java.time.LocalDateTime;

// Lo registrado de un beneficiario en un módulo. Si no hay fila, el módulo está SIN_INFORMACION.
@Entity
@Table(name = "avance_modulo", uniqueConstraints = @UniqueConstraint(columnNames = {"id_postulacion", "id_modulo"}))
@Getter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AvanceModulo {

    private static final BigDecimal NOTA_MAXIMA = BigDecimal.valueOf(100);

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_avance")
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_postulacion", nullable = false)
    private Postulacion postulacion;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_modulo", nullable = false)
    private Modulo modulo;

    @Enumerated(EnumType.STRING)
    @Column(name = "estado", nullable = false, length = 20, columnDefinition = "varchar(20) not null")
    private EstadoModulo estado;

    @Column(name = "nota", precision = 5, scale = 2)
    private BigDecimal nota;

    @Column(name = "evidencia", length = 500)
    private String evidencia;

    // Copia y no llave foránea: debe seguir diciendo quién lo registró aunque esa cuenta se elimine.
    @Column(name = "id_responsable")
    private Long idResponsable;

    @Column(name = "nombre_responsable", length = 250)
    private String nombreResponsable;

    @Column(name = "fecha", nullable = false)
    private LocalDateTime fecha;

    /** Un avance vacío, para completar con registrar(). */
    public static AvanceModulo de(Postulacion postulacion, Modulo modulo) {
        if (postulacion.getEstado() != EstadoPostulacion.ACEPTADA) {
            throw new BusinessException("Solo se registra el avance de postulaciones ACEPTADAS");
        }
        postulacion.verificarQueEsDeSuPrograma(modulo.getPrograma());
        return AvanceModulo.builder().postulacion(postulacion).modulo(modulo).estado(EstadoModulo.SIN_INFORMACION).build();
    }

    public void registrar(EstadoModulo nuevo, BigDecimal nuevaNota, String nuevaEvidencia) {
        String texto = nuevaEvidencia == null || nuevaEvidencia.isBlank() ? null : nuevaEvidencia.strip();
        if (nuevaNota != null && (nuevaNota.signum() < 0 || nuevaNota.compareTo(NOTA_MAXIMA) > 0)) {
            throw new BusinessException("La nota debe estar entre 0 y 100");
        }
        if (nuevo.esResultado() && nuevaNota == null && texto == null) {
            throw new BusinessException("Para aprobar o reprobar un módulo registra una nota o una evidencia");
        }
        estado = nuevo;
        nota = nuevo == EstadoModulo.SIN_INFORMACION ? null : nuevaNota;
        evidencia = nuevo == EstadoModulo.SIN_INFORMACION ? null : texto;
    }

    public void firmar(Long idUsuario, String nombre, LocalDateTime cuando) {
        idResponsable = idUsuario;
        nombreResponsable = nombre;
        fecha = cuando;
    }
}
