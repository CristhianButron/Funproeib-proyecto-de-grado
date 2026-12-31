package org.certificaciones.funproeibbackend.application.reportes.service;

import org.certificaciones.funproeibbackend.application.reportes.dto.ConfiguracionReporte;
import org.certificaciones.funproeibbackend.application.reportes.dto.FiltroReporte;
import org.certificaciones.funproeibbackend.application.reportes.dto.TablaReporte;
import org.certificaciones.funproeibbackend.domain.exception.BusinessException;
import org.certificaciones.funproeibbackend.domain.model.*;
import org.certificaciones.funproeibbackend.domain.model.enums.*;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DisplayName("Construcción de reportes: totales contra datos conocidos")
class ConstructorReporteTest {

    private static final LocalDate HOY = LocalDate.of(2026, 12, 31);

    private final Pais bolivia = Pais.builder().id(1L).nombre("Bolivia").build();
    private final Usuario ana = persona(1L, "Ana", Genero.FEMENINO, NivelEducativo.MAESTRIA, "La Paz");
    private final Usuario luis = persona(2L, "Luis", Genero.MASCULINO, NivelEducativo.TECNICO_MEDIO, "Cochabamba");
    private final Usuario eva = Usuario.builder().id(3L).nombre("Eva").apellidoPaterno("X").genero(Genero.FEMENINO).build();
    private final Programa curso25 = programa(10L, "2025", LocalDate.of(2025, 6, 1));
    private final Programa curso26 = programa(11L, "2026", LocalDate.of(2026, 6, 1));

    // Ana completó las dos ediciones: 4 beneficiarios, 3 personas.
    private final List<Postulacion> datos = List.of(aceptada(100L, ana, curso25, EstadoAprovechamiento.APROBADO),
            aceptada(101L, ana, curso26, EstadoAprovechamiento.PENDIENTE), aceptada(102L, luis, curso26, EstadoAprovechamiento.PENDIENTE),
            aceptada(103L, eva, curso26, EstadoAprovechamiento.PENDIENTE));
    private final Map<Long, BigDecimal> puntajes = Map.of(100L, new BigDecimal("80"), 101L, new BigDecimal("90"), 102L, new BigDecimal("65.5"));

    private Usuario persona(Long id, String nombre, Genero genero, NivelEducativo nivel, String ciudad) {
        return Usuario.builder().id(id).nombre(nombre).apellidoPaterno("X").genero(genero).nivelEducativo(nivel).fechaNacimiento(LocalDate.of(1990, 1, 1))
                .ciudad(Ciudad.builder().id(id).nombre(ciudad).pais(bolivia).build()).build();
    }

    private static Programa programa(Long id, String edicion, LocalDate fin) {
        return Programa.builder().id(id).nombre("Curso EIB").tipo(TipoPrograma.CURSO).edicion(edicion).fechaFin(fin).build();
    }

    private static Postulacion aceptada(Long id, Usuario usuario, Programa programa, EstadoAprovechamiento resultado) {
        return Postulacion.builder().id(id).usuario(usuario).programa(programa).estado(EstadoPostulacion.ACEPTADA)
                .estadoAprovechamiento(resultado.name()).build();
    }

    private TablaReporte resumen(List<Postulacion> beneficiarios, List<AgrupacionReporte> grupos, IndicadorReporte... indicadores) {
        return new ConstructorReporte(new ConfiguracionReporte(null, null, grupos, List.of(indicadores)), beneficiarios, puntajes, HOY).construir();
    }

    @Test
    @DisplayName("Por programa: cantidad, personas, porcentaje y promedio cuadran, y las ediciones no se mezclan")
    void porPrograma() {
        TablaReporte t = resumen(datos, List.of(AgrupacionReporte.PROGRAMA), IndicadorReporte.values());
        assertThat(t.filas()).containsExactly(
                List.of("Curso EIB (2025)", 1, 1, new BigDecimal("25.0"), new BigDecimal("80.00")),
                List.of("Curso EIB (2026)", 3, 3, new BigDecimal("75.0"), new BigDecimal("77.75")));
        // El promedio total sale de las notas (235.5 / 3), no de promediar los promedios; Eva no tiene nota y no cuenta como cero.
        assertThat(t.totales()).containsExactly("Total", 4, 3, new BigDecimal("100.0"), new BigDecimal("78.50"));
        assertThat(t.total()).isEqualTo(4);
    }

    @Test
    @DisplayName("Por ciudad y resultado: ordena los grupos y deja al final los que no tienen dato")
    void porCiudadYResultado() {
        TablaReporte t = resumen(datos, List.of(AgrupacionReporte.CIUDAD, AgrupacionReporte.RESULTADO), IndicadorReporte.CANTIDAD);
        assertThat(t.filas()).containsExactly(List.of("Cochabamba, Bolivia", "Pendiente", 1), List.of("La Paz, Bolivia", "Aprobado", 1),
                List.of("La Paz, Bolivia", "Pendiente", 1), List.of("Sin dato", "Pendiente", 1));
        assertThat(t.totales()).containsExactly("Total", null, 4);
    }

    @Test
    @DisplayName("Cualquier agrupación reparte a todos: la suma de los grupos es el total")
    void todasSuman() {
        for (AgrupacionReporte a : AgrupacionReporte.values()) {
            TablaReporte t = resumen(datos, List.of(a), IndicadorReporte.CANTIDAD);
            assertThat(t.filas().stream().mapToInt(f -> (Integer) f.get(1)).sum()).as(a.name()).isEqualTo(4);
        }
    }

    @Test
    @DisplayName("Lista: solo las columnas elegidas, en su orden, con textos legibles y vacío lo que falta")
    void lista() {
        var configuracion = new ConfiguracionReporte(null, List.of(CampoReporte.NIVEL_EDUCATIVO, CampoReporte.NOMBRE, CampoReporte.EDAD, CampoReporte.PUNTAJE), null, null);
        TablaReporte t = new ConstructorReporte(configuracion, datos, puntajes, HOY).construir();
        assertThat(t.columnas()).extracting("titulo").containsExactly("Nivel educativo", "Nombre completo", "Edad", "Puntaje de evaluación");
        assertThat(t.filas().get(0)).containsExactly("Maestría", "Ana X", 36, new BigDecimal("80"));
        assertThat(t.filas().get(3)).isEqualTo(Arrays.asList(null, "Eva X", null, null));
        assertThat(t.totales()).isNull();
    }

    @Test
    @DisplayName("Sin beneficiarios no divide entre cero")
    void vacio() {
        TablaReporte t = resumen(List.of(), List.of(AgrupacionReporte.GENERO), IndicadorReporte.values());
        assertThat(t.filas()).isEmpty();
        assertThat(t.totales()).containsExactly("Total", 0, 0, null, null);
    }

    @Test
    @DisplayName("Rechaza configuraciones sin sentido")
    void validaciones() {
        var g = AgrupacionReporte.GENERO;
        List<ConfiguracionReporte> invalidas = List.of(new ConfiguracionReporte(null, null, null, null),
                new ConfiguracionReporte(null, null, List.of(g), null),
                new ConfiguracionReporte(null, null, List.of(g, g), List.of(IndicadorReporte.CANTIDAD)),
                new ConfiguracionReporte(null, null, List.of(g, AgrupacionReporte.PAIS, AgrupacionReporte.ANIO), List.of(IndicadorReporte.CANTIDAD)),
                new ConfiguracionReporte(new FiltroReporte(null, null, null, null, null, null, null, HOY, HOY.minusDays(1)), List.of(CampoReporte.NOMBRE), null, null));
        for (ConfiguracionReporte c : invalidas) {
            assertThatThrownBy(c::validar).isInstanceOf(BusinessException.class);
        }
    }
}
