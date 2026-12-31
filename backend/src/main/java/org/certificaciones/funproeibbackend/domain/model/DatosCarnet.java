package org.certificaciones.funproeibbackend.domain.model;

// Lo que se pudo leer de un carnet; null = no se encontró ese dato.
// ciReverso solo viene si también se leyó el número del anverso; vencimiento, como 2021-05-02.
// El carnet antiguo no separa nombres de apellidos: ahí solo viene nombreCompleto.
public record DatosCarnet(Campo ci, Campo complemento, Campo nombres, Campo apellidos, Campo nombreCompleto,
                          Campo ciReverso, Campo vencimiento) {

    public static final DatosCarnet ILEGIBLE = new DatosCarnet(null, null, null, null, null, null, null);

    /** Confianza de 0 a 1. */
    public record Campo(String valor, double confianza) {
    }
}
