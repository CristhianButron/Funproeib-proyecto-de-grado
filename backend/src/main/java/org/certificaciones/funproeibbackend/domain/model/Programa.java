package org.certificaciones.funproeibbackend.domain.model;

import org.certificaciones.funproeibbackend.domain.model.enums.EstadoPrograma;
import org.certificaciones.funproeibbackend.domain.model.enums.TipoPrograma;
import jakarta.persistence.*;
import lombok.*;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "programa")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Programa {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_programa")
    private Long id;

    @Column(name = "nombre", nullable = false, length = 150)
    private String nombre;

    @Enumerated(EnumType.STRING)
    @Column(name = "tipo", nullable = false, length = 20)
    private TipoPrograma tipo;

    @Column(name = "edicion", length = 10)
    private String edicion;

    @Column(name = "fecha_inicio", nullable = false)
    private LocalDate fechaInicio;

    @Column(name = "fecha_fin", nullable = false)
    private LocalDate fechaFin;

    @Column(name = "cupos_disponibles", nullable = false)
    private Integer cuposDisponibles;

    @Enumerated(EnumType.STRING)
    @Column(name = "estado", nullable = false, length = 20)
    private EstadoPrograma estado;

    // Contenido público de la convocatoria; los requisitos mostrados ahí son los ReqDocumento existentes, no una lista aparte.
    @Column(name = "descripcion", columnDefinition = "TEXT")
    private String descripcion;

    // Registros propios y no solo nombres: el avance de cada beneficiario apunta a su módulo aunque se renombre o cambie de lugar.
    @OneToMany(mappedBy = "programa", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("orden")
    @Builder.Default
    private List<Modulo> modulos = new ArrayList<>();

    // De qué programa se copió esta edición; vacío si se creó desde cero.
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_programa_origen")
    private Programa origen;

    /** Copia del contenido de este programa, en borrador y con sus propias fechas y cupos. No incluye postulaciones. */
    public Programa nuevaEdicion(String edicion, LocalDate fechaInicio, LocalDate fechaFin, Integer cuposDisponibles) {
        Programa copia = Programa.builder()
                .nombre(nombre)
                .tipo(tipo)
                .descripcion(descripcion)
                .edicion(edicion)
                .fechaInicio(fechaInicio)
                .fechaFin(fechaFin)
                .cuposDisponibles(cuposDisponibles)
                .estado(EstadoPrograma.BORRADOR)
                .origen(this)
                .build();
        modulos.forEach(m -> copia.agregarModulo(m.getNombre()));
        return copia;
    }

    /** Agrega un módulo al final. */
    public void agregarModulo(String nombreModulo) {
        modulos.add(Modulo.builder().programa(this).nombre(nombreModulo).orden(modulos.size()).build());
    }

    // Cuenta como finalizado desde el propio día de fechaFin.
    public boolean haFinalizado(LocalDate hoy) {
        return !fechaFin.isAfter(hoy);
    }
}