package org.certificaciones.funproeibbackend.application.port;

import org.certificaciones.funproeibbackend.domain.model.DatosCarnet;

// Lee el texto de las dos fotos de un carnet. Qué herramienta lo hace es asunto del adaptador.
public interface LectorCarnet {

    boolean habilitado();

    /** Lanza una excepción solo si vale la pena reintentar; una foto que no se entiende devuelve DatosCarnet.ILEGIBLE. */
    DatosCarnet leer(byte[] anverso, byte[] reverso);
}
