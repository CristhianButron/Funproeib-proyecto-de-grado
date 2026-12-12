package org.certificaciones.funproeibbackend.application.usuarios.service;

import org.certificaciones.funproeibbackend.domain.exception.BusinessException;
import org.certificaciones.funproeibbackend.domain.model.enums.NivelEducativo;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

// Reglas de los datos personales que comparten el registro y la edición del perfil.
final class DatosPersonales {

    private DatosPersonales() {
    }

    // Solo quien cursó/cursa secundaria puede no tener carrera todavía; para el resto es obligatoria.
    static void validarCarrerasRequeridas(NivelEducativo nivelEducativo, List<String> carreras) {
        if (nivelEducativo != NivelEducativo.SECUNDARIA && (carreras == null || carreras.isEmpty())) {
            throw new BusinessException("Debe indicar al menos una carrera o profesión");
        }
    }

    // Todo dato de texto se guarda en mayúsculas (salvo el correo) para que los reportes sean consistentes.
    static String mayus(String texto) {
        return texto == null ? null : texto.toUpperCase();
    }

    // Collectors.toList() y no Stream.toList(): Hibernate necesita mutar esta colección al sincronizarla.
    static List<String> mayus(List<String> textos) {
        if (textos == null) {
            return new ArrayList<>();
        }
        return textos.stream().map(DatosPersonales::mayus).collect(Collectors.toCollection(ArrayList::new));
    }
}
