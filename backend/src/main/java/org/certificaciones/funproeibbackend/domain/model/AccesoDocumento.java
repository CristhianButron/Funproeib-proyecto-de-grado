package org.certificaciones.funproeibbackend.domain.model;

import jakarta.persistence.*;
import lombok.*;
import org.certificaciones.funproeibbackend.domain.model.enums.AccionDocumento;

import java.time.LocalDateTime;

// Quién abrió o descargó una versión de un documento. Solo se agregan filas.
// Documento y usuario son copias, no llaves foráneas: el registro queda aunque se quite el documento o se elimine a quien lo abrió.
@Entity
@Table(name = "acceso_documento", indexes = @Index(name = "idx_acceso_documento", columnList = "id_documento"))
@Getter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AccesoDocumento {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_acceso")
    private Long id;

    @Column(name = "id_documento", nullable = false)
    private Long idDocumento;

    @Column(name = "numero_version", nullable = false)
    private int numeroVersion;

    @Enumerated(EnumType.STRING)
    @Column(name = "accion", nullable = false, length = 20)
    private AccionDocumento accion;

    @Column(name = "id_usuario")
    private Long idUsuario;

    @Column(name = "nombre_usuario", length = 250)
    private String nombreUsuario;

    @Column(name = "fecha", nullable = false)
    private LocalDateTime fecha;
}
