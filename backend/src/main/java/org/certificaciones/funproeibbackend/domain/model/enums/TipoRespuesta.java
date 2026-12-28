package org.certificaciones.funproeibbackend.domain.model.enums;

// Qué clase de dato espera una pregunta. Cómo se valida y se guarda cada uno: PreguntaPostulacion.normalizar().
public enum TipoRespuesta {
    TEXTO, NUMERO, FECHA, BOOLEANO, SELECCION_UNICA, SELECCION_MULTIPLE;

    public boolean esSeleccion() {
        return this == SELECCION_UNICA || this == SELECCION_MULTIPLE;
    }

    public boolean admiteRango() {
        return this == NUMERO || this == FECHA;
    }

    /** Solo una respuesta cerrada y única puede decidir si se muestra otra pregunta. */
    public boolean puedeCondicionar() {
        return this == BOOLEANO || this == SELECCION_UNICA;
    }
}
