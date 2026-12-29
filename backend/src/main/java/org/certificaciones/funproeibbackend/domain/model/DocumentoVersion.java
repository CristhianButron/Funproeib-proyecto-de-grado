package org.certificaciones.funproeibbackend.domain.model;

import jakarta.persistence.*;
import lombok.*;
import org.certificaciones.funproeibbackend.domain.model.enums.EstadoDocumento;
import org.certificaciones.funproeibbackend.domain.model.enums.TipoDocumento;

import java.time.LocalDate;
import java.time.LocalDateTime;

// Cada archivo o enlace entregado para un documento, con el resultado de su revisión. No se reemplaza: la corrección es otra versión.
@Entity
@Table(name = "documento_version", uniqueConstraints = @UniqueConstraint(name = "uk_documento_version", columnNames = {"id_documento", "numero"}))
@Getter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class DocumentoVersion {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_version")
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_documento", nullable = false)
    private Documento documento;

    @Column(name = "numero", nullable = false)
    private int numero;

    @Column(name = "ruta_archivo", length = 255)
    private String rutaArchivo;

    @Enumerated(EnumType.STRING)
    @Column(name = "tipo", length = 10)
    private TipoDocumento tipo;

    @Column(name = "fecha_carga", nullable = false)
    private LocalDateTime fechaCarga;

    @Setter(AccessLevel.PACKAGE)
    @Column(name = "emisor", length = DatosEmision.EMISOR_MAXIMO)
    private String emisor;

    @Setter(AccessLevel.PACKAGE)
    @Column(name = "fecha_emision")
    private LocalDate fechaEmision;

    // Autor y revisor son copias, no llaves foráneas: el historial debe seguir diciendo quién fue aunque esa cuenta se elimine.
    // Autor null = se subió antes de que existiera este registro.
    @Column(name = "id_autor")
    private Long idAutor;

    @Column(name = "nombre_autor", length = 250)
    private String nombreAutor;

    @Setter(AccessLevel.PACKAGE)
    @Enumerated(EnumType.STRING)
    @Column(name = "estado", nullable = false, length = 20)
    private EstadoDocumento estado;

    @Setter(AccessLevel.PACKAGE)
    @Column(name = "motivo", length = Documento.MOTIVO_MAXIMO)
    private String motivo;

    @Setter(AccessLevel.PACKAGE)
    @Column(name = "id_revisor")
    private Long idRevisor;

    @Setter(AccessLevel.PACKAGE)
    @Column(name = "nombre_revisor", length = 250)
    private String nombreRevisor;

    @Setter(AccessLevel.PACKAGE)
    @Column(name = "fecha_revision")
    private LocalDateTime fechaRevision;
}
