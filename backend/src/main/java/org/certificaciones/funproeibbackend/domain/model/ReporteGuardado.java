package org.certificaciones.funproeibbackend.domain.model;

import jakarta.persistence.*;
import lombok.*;
import org.certificaciones.funproeibbackend.domain.model.enums.*;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

// Configuración con nombre para volver a generar un reporte. Guarda qué mostrar, nunca los datos: cada quien ve los suyos al abrirlo.
@Entity
@Table(name = "reporte_guardado")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ReporteGuardado {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_reporte")
    private Long id;

    @Column(name = "nombre", nullable = false, length = 100)
    private String nombre;

    // Si no, solo lo ve su autor.
    @Column(name = "compartido", nullable = false)
    private boolean compartido;

    @Column(name = "id_autor", nullable = false)
    private Long idAutor;

    // Copia: debe seguir diciendo quién lo hizo aunque esa cuenta se elimine.
    @Column(name = "nombre_autor", length = 250)
    private String nombreAutor;

    @Column(name = "actualizado", nullable = false)
    private LocalDateTime actualizado;

    @Enumerated(EnumType.STRING)
    @Column(name = "tipo_programa", length = 20)
    private TipoPrograma tipoPrograma;

    @Column(name = "id_programa")
    private Long idPrograma;

    @Enumerated(EnumType.STRING)
    @Column(name = "genero", length = 20)
    private Genero genero;

    @Enumerated(EnumType.STRING)
    @Column(name = "nivel_educativo", length = 30)
    private NivelEducativo nivelEducativo;

    @Column(name = "id_pais")
    private Long idPais;

    @Column(name = "id_ciudad")
    private Long idCiudad;

    @Enumerated(EnumType.STRING)
    @Column(name = "resultado", length = 20)
    private EstadoAprovechamiento resultado;

    @Column(name = "fecha_desde")
    private LocalDate fechaDesde;

    @Column(name = "fecha_hasta")
    private LocalDate fechaHasta;

    // Listas en el orden elegido, separadas por coma. Texto y no enum: agregar una columna nueva no debe chocar con una restricción de la base.
    @Getter(AccessLevel.NONE)
    @Setter(AccessLevel.NONE)
    @Column(name = "columnas", nullable = false, length = 500)
    private String columnas;

    @Getter(AccessLevel.NONE)
    @Setter(AccessLevel.NONE)
    @Column(name = "agrupaciones", nullable = false, length = 200)
    private String agrupaciones;

    @Getter(AccessLevel.NONE)
    @Setter(AccessLevel.NONE)
    @Column(name = "indicadores", nullable = false, length = 200)
    private String indicadores;

    public void elegir(List<CampoReporte> campos, List<AgrupacionReporte> grupos, List<IndicadorReporte> medidas) {
        columnas = unir(campos);
        agrupaciones = unir(grupos);
        indicadores = unir(medidas);
    }

    public List<CampoReporte> columnasElegidas() {
        return separar(columnas, CampoReporte.class);
    }

    public List<AgrupacionReporte> agrupacionesElegidas() {
        return separar(agrupaciones, AgrupacionReporte.class);
    }

    public List<IndicadorReporte> indicadoresElegidos() {
        return separar(indicadores, IndicadorReporte.class);
    }

    private static String unir(List<? extends Enum<?>> valores) {
        return valores.stream().map(Enum::name).collect(Collectors.joining(","));
    }

    private static <E extends Enum<E>> List<E> separar(String texto, Class<E> tipo) {
        return texto == null || texto.isEmpty() ? List.of() : Arrays.stream(texto.split(",")).map(v -> Enum.valueOf(tipo, v)).toList();
    }
}
