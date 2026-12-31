package org.certificaciones.funproeibbackend.domain.model;

// Lo que se pudo leer de un carnet; null = no se encontró ese dato.
// El carnet antiguo no separa nombres de apellidos: ahí solo viene nombreCompleto.
public record DatosCarnet(Campo ci, Campo complemento, Campo nombres, Campo apellidos, Campo nombreCompleto) {

    public static final DatosCarnet ILEGIBLE = new DatosCarnet(null, null, null, null, null);

    /** Confianza de 0 a 1. */
    public record Campo(String valor, double confianza) {
    }
}
