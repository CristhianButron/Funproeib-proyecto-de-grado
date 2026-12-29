package org.certificaciones.funproeibbackend.domain.model;

import org.certificaciones.funproeibbackend.domain.model.enums.EstadoModulo;

import java.util.Collection;

/**
 * Avance consolidado de un beneficiario en un programa. El porcentaje es de módulos aprobados sobre el total;
 * los que no tienen información se cuentan aparte, nunca como reprobados. Es null si el programa no tiene módulos.
 */
public record ResumenAvance(int total, int aprobados, int reprobados, int enCurso, int sinInformacion, Integer porcentaje) {

    public static ResumenAvance calcular(int totalModulos, Collection<AvanceModulo> avances) {
        int aprobados = contar(avances, EstadoModulo.APROBADO);
        int reprobados = contar(avances, EstadoModulo.REPROBADO);
        int enCurso = contar(avances, EstadoModulo.EN_CURSO);
        // División entera a propósito: 100 % solo aparece cuando todos los módulos están aprobados.
        return new ResumenAvance(totalModulos, aprobados, reprobados, enCurso,
                totalModulos - aprobados - reprobados - enCurso,
                totalModulos == 0 ? null : aprobados * 100 / totalModulos);
    }

    private static int contar(Collection<AvanceModulo> avances, EstadoModulo estado) {
        return (int) avances.stream().filter(a -> a.getEstado() == estado).count();
    }
}
