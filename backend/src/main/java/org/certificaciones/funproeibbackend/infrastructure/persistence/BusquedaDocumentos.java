package org.certificaciones.funproeibbackend.infrastructure.persistence;

import jakarta.persistence.criteria.*;
import org.certificaciones.funproeibbackend.domain.model.*;
import org.springframework.data.jpa.domain.Specification;

import java.text.Normalizer;
import java.util.ArrayList;
import java.util.List;

// Traduce FiltroDocumentos a condiciones de la consulta: filtrar después de paginar daría páginas incompletas y un total equivocado.
final class BusquedaDocumentos {

    // Las mayúsculas van aparte porque lower() no convierte las letras con tilde en todas las configuraciones de PostgreSQL.
    private static final String CON_TILDE = "ÁÉÍÓÚÜÑáéíóúüñ";
    private static final String SIN_TILDE = "AEIOUUNaeiouun";

    private BusquedaDocumentos() {
    }

    static Specification<Documento> con(FiltroDocumentos filtro) {
        return (documento, consulta, cb) -> {
            Path<Postulacion> postulacion = documento.get("postulacion");
            Path<Long> idPrograma = postulacion.get("programa").get("id");
            List<Predicate> condiciones = new ArrayList<>();
            if (filtro.programasPermitidos() != null) {
                condiciones.add(idPrograma.in(filtro.programasPermitidos()));
            }
            if (filtro.idPrograma() != null) {
                condiciones.add(cb.equal(idPrograma, filtro.idPrograma()));
            }
            if (filtro.categoria() != null) {
                condiciones.add(cb.equal(documento.get("reqDocumento").get("categoria"), filtro.categoria()));
            }
            if (filtro.formato() != null) {
                condiciones.add(cb.equal(documento.get("tipo"), filtro.formato()));
            }
            if (filtro.estado() != null) {
                condiciones.add(cb.equal(documento.get("estado"), filtro.estado()));
            }
            if (filtro.desde() != null) {
                condiciones.add(cb.greaterThanOrEqualTo(documento.get("fechaCarga"), filtro.desde()));
            }
            if (filtro.hasta() != null) {
                condiciones.add(cb.lessThanOrEqualTo(documento.get("fechaCarga"), filtro.hasta()));
            }
            // Deben aparecer todas las palabras, en cualquier orden: "titulo perez" encuentra el título de Ana Pérez.
            for (String palabra : palabras(filtro.texto())) {
                condiciones.add(cb.like(textoBuscable(documento, postulacion, cb), "%" + escapar(palabra) + "%", '!'));
            }
            return cb.and(condiciones.toArray(Predicate[]::new));
        };
    }

    private static Expression<String> textoBuscable(Path<Documento> documento, Path<Postulacion> postulacion, CriteriaBuilder cb) {
        Path<Usuario> usuario = postulacion.get("usuario");
        // concat_ws omite los nulos (apellido materno, emisor).
        Expression<String> junto = cb.function("concat_ws", String.class, cb.literal(" "),
                usuario.get("nombre"), usuario.get("apellidoPaterno"), usuario.get("apellidoMaterno"), usuario.get("ci"),
                documento.get("reqDocumento").get("nombreDocumento"), documento.get("emisor"));
        return cb.lower(cb.function("translate", String.class, junto, cb.literal(CON_TILDE), cb.literal(SIN_TILDE)));
    }

    private static List<String> palabras(String texto) {
        if (texto == null || texto.isBlank()) {
            return List.of();
        }
        String sinTildes = Normalizer.normalize(texto.strip(), Normalizer.Form.NFD).replaceAll("\\p{M}", "");
        return List.of(sinTildes.toLowerCase().split("\\s+"));
    }

    private static String escapar(String palabra) {
        return palabra.replace("!", "!!").replace("%", "!%").replace("_", "!_");
    }
}
