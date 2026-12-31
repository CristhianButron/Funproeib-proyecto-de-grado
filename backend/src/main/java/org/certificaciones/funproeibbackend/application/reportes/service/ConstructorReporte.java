package org.certificaciones.funproeibbackend.application.reportes.service;

import org.certificaciones.funproeibbackend.application.reportes.dto.ConfiguracionReporte;
import org.certificaciones.funproeibbackend.application.reportes.dto.TablaReporte;
import org.certificaciones.funproeibbackend.application.reportes.dto.TablaReporte.Columna;
import org.certificaciones.funproeibbackend.application.reportes.dto.TablaReporte.Tipo;
import org.certificaciones.funproeibbackend.domain.model.Ciudad;
import org.certificaciones.funproeibbackend.domain.model.Postulacion;
import org.certificaciones.funproeibbackend.domain.model.Programa;
import org.certificaciones.funproeibbackend.domain.model.Usuario;
import org.certificaciones.funproeibbackend.domain.model.enums.AgrupacionReporte;
import org.certificaciones.funproeibbackend.domain.model.enums.CampoReporte;
import org.certificaciones.funproeibbackend.domain.model.enums.IndicadorReporte;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.Collator;
import java.time.LocalDate;
import java.time.Period;
import java.util.*;
import java.util.stream.Collectors;

/** Arma la tabla de un reporte a partir de los beneficiarios ya filtrados. No consulta nada: con los mismos datos da siempre lo mismo. */
final class ConstructorReporte {

    private static final String SIN_DATO = "Sin dato";
    private static final Map<String, String> CON_TILDE = Map.of("TECNICO_MEDIO", "Técnico medio", "TECNICO_SUPERIOR", "Técnico superior",
            "ESPECIALIZACION", "Especialización", "MAESTRIA", "Maestría", "PREFIERO_NO_INDICAR", "Prefiere no indicar");

    private final ConfiguracionReporte configuracion;
    private final List<Postulacion> beneficiarios;
    private final Map<Long, BigDecimal> puntajes;
    private final LocalDate hoy;

    /** @param puntajes por id de postulación; las que no tienen evaluación no aparecen */
    ConstructorReporte(ConfiguracionReporte configuracion, List<Postulacion> beneficiarios, Map<Long, BigDecimal> puntajes, LocalDate hoy) {
        this.configuracion = configuracion;
        this.beneficiarios = beneficiarios;
        this.puntajes = puntajes;
        this.hoy = hoy;
    }

    TablaReporte construir() {
        return configuracion.esResumen() ? resumen() : lista();
    }

    // --- Lista de personas ---

    private TablaReporte lista() {
        List<Columna> columnas = configuracion.columnas().stream().map(c -> new Columna(c.name(), c.getTitulo(), tipo(c))).toList();
        List<List<Object>> filas = beneficiarios.stream()
                .map(p -> fila(configuracion.columnas().stream().map(c -> valor(c, p)).toList()))
                .toList();
        return new TablaReporte(columnas, filas, null, beneficiarios.size());
    }

    private static Tipo tipo(CampoReporte campo) {
        return switch (campo) {
            case EDAD -> Tipo.ENTERO;
            case PUNTAJE -> Tipo.DECIMAL;
            case FECHA_FIN -> Tipo.FECHA;
            default -> Tipo.TEXTO;
        };
    }

    // Optional porque List.toList() y los mapas no llevan null con comodidad; se resuelve en fila().
    private Optional<Object> valor(CampoReporte campo, Postulacion p) {
        Usuario u = p.getUsuario();
        Programa pr = p.getPrograma();
        return Optional.ofNullable(switch (campo) {
            case NOMBRE -> u.getNombreCompleto();
            case CI -> u.getCi();
            case CORREO -> u.getCorreo();
            case TELEFONO -> u.getTelefono();
            case GENERO -> texto(u.getGenero());
            case EDAD -> u.getFechaNacimiento() == null ? null : Period.between(u.getFechaNacimiento(), hoy).getYears();
            case NIVEL_EDUCATIVO -> texto(u.getNivelEducativo());
            case AUTOIDENTIFICACION -> u.getAutoidentificacionEtnica();
            case CIUDAD -> u.getCiudad() == null ? null : u.getCiudad().getNombre();
            case PAIS -> pais(u);
            case PROGRAMA -> pr.getNombre();
            case TIPO_PROGRAMA -> texto(pr.getTipo());
            case EDICION -> pr.getEdicion();
            case FECHA_FIN -> pr.getFechaFin();
            case RESULTADO -> texto(p.getEstadoAprovechamiento());
            case PUNTAJE -> puntajes.get(p.getId());
        });
    }

    private static List<Object> fila(List<Optional<Object>> valores) {
        List<Object> fila = new ArrayList<>();
        valores.forEach(v -> fila.add(v.orElse(null)));
        return fila;
    }

    // --- Resumen agrupado ---

    // La clave distingue lo que se llama igual (dos ediciones, dos ciudades); el texto es lo que se muestra y ordena.
    private record Grupo(Object clave, String texto) {
    }

    private TablaReporte resumen() {
        List<Columna> columnas = new ArrayList<>();
        configuracion.agrupaciones().forEach(a -> columnas.add(new Columna(a.name(), a.getTitulo(), Tipo.TEXTO)));
        configuracion.indicadores().forEach(i -> columnas.add(new Columna(i.name(), i.getTitulo(), tipo(i))));

        Map<List<Grupo>, List<Postulacion>> grupos = beneficiarios.stream()
                .collect(Collectors.groupingBy(p -> configuracion.agrupaciones().stream().map(a -> grupo(a, p)).toList()));
        List<List<Object>> filas = grupos.entrySet().stream()
                .sorted(Map.Entry.comparingByKey(ConstructorReporte::comparar))
                .map(g -> {
                    List<Object> fila = new ArrayList<>(g.getKey().stream().map(Grupo::texto).toList());
                    fila.addAll(indicadores(g.getValue()));
                    return fila;
                }).toList();

        List<Object> totales = new ArrayList<>(Collections.nCopies(configuracion.agrupaciones().size(), null));
        totales.set(0, "Total");
        totales.addAll(indicadores(beneficiarios));
        return new TablaReporte(columnas, filas, totales, beneficiarios.size());
    }

    private static Tipo tipo(IndicadorReporte indicador) {
        return switch (indicador) {
            case CANTIDAD, PERSONAS -> Tipo.ENTERO;
            case PORCENTAJE -> Tipo.PORCENTAJE;
            case PROMEDIO_PUNTAJE -> Tipo.DECIMAL;
        };
    }

    private Grupo grupo(AgrupacionReporte agrupacion, Postulacion p) {
        Usuario u = p.getUsuario();
        Programa pr = p.getPrograma();
        Ciudad ciudad = u.getCiudad();
        return switch (agrupacion) {
            case PROGRAMA -> new Grupo(pr.getId(), pr.getEdicion() == null || pr.getEdicion().isBlank() ? pr.getNombre()
                    : pr.getNombre() + " (" + pr.getEdicion() + ")");
            case TIPO_PROGRAMA -> porTexto(texto(pr.getTipo()));
            case ANIO -> porTexto(String.valueOf(pr.getFechaFin().getYear()));
            case GENERO -> porTexto(texto(u.getGenero()));
            case CIUDAD -> ciudad == null ? porTexto(null) : new Grupo(ciudad.getId(), ciudad.getNombre() + ", " + pais(u));
            case PAIS -> porTexto(pais(u));
            case NIVEL_EDUCATIVO -> porTexto(texto(u.getNivelEducativo()));
            case RESULTADO -> porTexto(texto(p.getEstadoAprovechamiento()));
        };
    }

    private static Grupo porTexto(String texto) {
        return texto == null ? new Grupo(null, SIN_DATO) : new Grupo(texto, texto);
    }

    private static int comparar(List<Grupo> a, List<Grupo> b) {
        Collator orden = Collator.getInstance(new Locale("es"));
        for (int i = 0; i < a.size(); i++) {
            Grupo x = a.get(i);
            Grupo y = b.get(i);
            int c = Boolean.compare(x.clave() == null, y.clave() == null); // sin dato, al final
            if (c == 0) {
                c = orden.compare(x.texto(), y.texto());
            }
            if (c == 0) {
                c = String.valueOf(x.clave()).compareTo(String.valueOf(y.clave()));
            }
            if (c != 0) {
                return c;
            }
        }
        return 0;
    }

    private List<Object> indicadores(List<Postulacion> grupo) {
        List<Object> valores = new ArrayList<>();
        for (IndicadorReporte indicador : configuracion.indicadores()) {
            valores.add(switch (indicador) {
                case CANTIDAD -> grupo.size();
                case PERSONAS -> (int) grupo.stream().map(p -> p.getUsuario().getId()).distinct().count();
                case PORCENTAJE -> beneficiarios.isEmpty() ? null : BigDecimal.valueOf(grupo.size() * 100L)
                        .divide(BigDecimal.valueOf(beneficiarios.size()), 1, RoundingMode.HALF_UP);
                case PROMEDIO_PUNTAJE -> promedio(grupo);
            });
        }
        return valores;
    }

    // Solo entre quienes tienen evaluación: contar a los demás como cero bajaría el promedio sin motivo.
    private BigDecimal promedio(List<Postulacion> grupo) {
        List<BigDecimal> notas = grupo.stream().map(p -> puntajes.get(p.getId())).filter(Objects::nonNull).toList();
        return notas.isEmpty() ? null
                : notas.stream().reduce(BigDecimal.ZERO, BigDecimal::add).divide(BigDecimal.valueOf(notas.size()), 2, RoundingMode.HALF_UP);
    }

    // --- Textos ---

    private static String pais(Usuario u) {
        return u.getCiudad() == null || u.getCiudad().getPais() == null ? null : u.getCiudad().getPais().getNombre();
    }

    private static String texto(Object valor) {
        if (valor == null) {
            return null;
        }
        String nombre = valor.toString();
        String normal = nombre.toLowerCase(Locale.ROOT).replace('_', ' ');
        return CON_TILDE.getOrDefault(nombre, Character.toUpperCase(normal.charAt(0)) + normal.substring(1));
    }
}
