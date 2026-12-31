package org.certificaciones.funproeibbackend.application.port;

import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.function.ToLongFunction;

// Restricción de un evaluador a sus programas asignados, según el usuario autenticado en la petición actual.
public interface AccesoPrograma {

    /** Lanza una excepción de acceso denegado si el usuario actual no puede tocar el programa. */
    void verificarAcceso(Long idPrograma);

    /** Igual que verificarAcceso, pero basta con tener acceso a uno de los programas (p. ej. los de un postulante). */
    void verificarAccesoAAlguno(List<Long> idsProgramas);

    /** Los únicos programas que puede ver el usuario actual; vacío = sin restricción. Para filtrar dentro de una consulta. */
    Optional<Set<Long>> programasPermitidos();

    <T> List<T> filtrarPorAsignacion(List<T> items, ToLongFunction<T> idPrograma);
}
