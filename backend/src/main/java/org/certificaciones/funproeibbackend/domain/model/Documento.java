package org.certificaciones.funproeibbackend.domain.model;

import jakarta.persistence.*;
import lombok.*;
import org.certificaciones.funproeibbackend.domain.exception.BusinessException;
import org.certificaciones.funproeibbackend.domain.model.enums.EstadoDocumento;
import org.certificaciones.funproeibbackend.domain.model.enums.TipoDocumento;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;

// Lo entregado para un requisito de una postulación: uno solo por requisito (índice uk_documento_requisito, ver migración 006).
// ruta, tipo, fechas, emisor y estado son los de la versión actual; el historial completo está en "versiones".
@Entity
@Table(name = "documento")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Documento {

    public static final int MOTIVO_MAXIMO = 500;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_documento")
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_postulacion", nullable = false)
    private Postulacion postulacion;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_req_doc", nullable = false)
    private ReqDocumento reqDocumento;

    @Column(name = "ruta_archivo", length = 255)
    private String rutaArchivo;

    @Enumerated(EnumType.STRING)
    @Column(name = "tipo", length = 10)
    private TipoDocumento tipo;

    @Column(name = "fecha_carga", nullable = false)
    private LocalDate fechaCarga;

    @Setter(AccessLevel.NONE)
    @Column(name = "emisor", length = DatosEmision.EMISOR_MAXIMO)
    private String emisor;

    @Setter(AccessLevel.NONE)
    @Column(name = "fecha_emision")
    private LocalDate fechaEmision;

    // Sin setter: solo cambia con agregarVersion(), aprobar() y observar().
    @Setter(AccessLevel.NONE)
    @Builder.Default
    @Enumerated(EnumType.STRING)
    @Column(name = "estado", nullable = false, length = 20, columnDefinition = "varchar(20) not null default 'PENDIENTE'")
    private EstadoDocumento estado = EstadoDocumento.PENDIENTE;

    @Setter(AccessLevel.NONE)
    @Builder.Default
    @OneToMany(mappedBy = "documento", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("numero")
    private List<DocumentoVersion> versiones = new ArrayList<>();

    /** La primera entrega, o la corrección de una versión observada. */
    public void agregarVersion(String ruta, TipoDocumento tipoArchivo, Long idAutor, String nombreAutor, LocalDateTime ahora) {
        verificarQueAdmiteVersion();
        versiones.add(DocumentoVersion.builder()
                .documento(this)
                .numero(versiones.size() + 1)
                .rutaArchivo(ruta)
                .tipo(tipoArchivo)
                .fechaCarga(ahora)
                .idAutor(idAutor)
                .nombreAutor(nombreAutor)
                .estado(EstadoDocumento.PENDIENTE)
                .build());
        rutaArchivo = ruta;
        tipo = tipoArchivo;
        fechaCarga = ahora.toLocalDate();
        estado = EstadoDocumento.PENDIENTE;
        emisor = null;
        fechaEmision = null;
    }

    /** Datos de la versión actual: los escribe quien la entrega y los puede corregir quien la revisa. */
    public void describir(DatosEmision datos) {
        DocumentoVersion actual = versionActual();
        actual.setEmisor(datos.emisor());
        actual.setFechaEmision(datos.fechaEmision());
        emisor = datos.emisor();
        fechaEmision = datos.fechaEmision();
    }

    public DocumentoVersion versionActual() {
        return versiones.get(versiones.size() - 1);
    }

    public void verificarQueAdmiteVersion() {
        if (!versiones.isEmpty() && estado != EstadoDocumento.OBSERVADO) {
            throw new BusinessException(estado == EstadoDocumento.APROBADO
                    ? "Este documento ya fue aprobado"
                    : "Ya cargaste este documento y está en revisión. Si te equivocaste, quítalo y vuelve a subirlo");
        }
    }

    public void aprobar(Long idRevisor, String nombreRevisor, LocalDateTime ahora) {
        if (estado != EstadoDocumento.PENDIENTE) {
            throw new BusinessException("Solo se puede aprobar un documento pendiente de revisión");
        }
        revisar(EstadoDocumento.APROBADO, null, idRevisor, nombreRevisor, ahora);
    }

    /** También se puede observar uno aprobado, para corregir un error de quien lo revisó. */
    public void observar(String motivo, Long idRevisor, String nombreRevisor, LocalDateTime ahora) {
        if (estado == EstadoDocumento.OBSERVADO) {
            throw new BusinessException("Este documento ya está observado: falta que el postulante suba la corrección");
        }
        if (motivo == null || motivo.isBlank()) {
            throw new BusinessException("Debes escribir el motivo de la observación");
        }
        if (motivo.strip().length() > MOTIVO_MAXIMO) {
            throw new BusinessException("El motivo no puede superar los " + MOTIVO_MAXIMO + " caracteres");
        }
        if (!postulacion.getEstado().enTramite()) {
            throw new BusinessException("Solo se puede observar un documento mientras la postulación está en trámite");
        }
        revisar(EstadoDocumento.OBSERVADO, motivo.strip(), idRevisor, nombreRevisor, ahora);
    }

    private void revisar(EstadoDocumento resultado, String motivo, Long idRevisor, String nombreRevisor, LocalDateTime ahora) {
        DocumentoVersion actual = versionActual();
        actual.setEstado(resultado);
        actual.setMotivo(motivo);
        actual.setIdRevisor(idRevisor);
        actual.setNombreRevisor(nombreRevisor);
        actual.setFechaRevision(ahora);
        estado = resultado;
    }

    /** Solo una primera entrega que nadie revisó: después de una revisión, el historial se conserva. */
    public boolean puedeQuitarse() {
        return versiones.size() <= 1 && estado == EstadoDocumento.PENDIENTE;
    }

    public Optional<DocumentoVersion> version(int numero) {
        return versiones.stream().filter(v -> v.getNumero() == numero).findFirst();
    }

    /** Todos los archivos guardados de este documento, de cualquier versión; los enlaces no cuentan. */
    public List<String> rutasDeArchivos() {
        return Stream.concat(
                        versiones.stream().filter(v -> v.getTipo() != TipoDocumento.ENLACE).map(DocumentoVersion::getRutaArchivo),
                        Stream.of(this).filter(d -> d.tipo != TipoDocumento.ENLACE).map(Documento::getRutaArchivo))
                .filter(ruta -> ruta != null)
                .distinct()
                .toList();
    }
}
