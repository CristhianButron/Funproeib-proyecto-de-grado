package org.certificaciones.funproeibbackend.application.comun.dto;

// Archivo recibido por un caso de uso, sin depender de MultipartFile (detalle de la capa web).
public record ArchivoSubido(String nombreOriginal, byte[] contenido) {

    public boolean estaVacio() {
        return contenido == null || contenido.length == 0;
    }

    public long tamano() {
        return contenido == null ? 0 : contenido.length;
    }

    // Extensión en minúsculas y sin punto; vacía si el nombre no tiene.
    public String extension() {
        if (nombreOriginal == null) {
            return "";
        }
        int punto = nombreOriginal.lastIndexOf('.');
        return punto >= 0 && punto < nombreOriginal.length() - 1
                ? nombreOriginal.substring(punto + 1).toLowerCase()
                : "";
    }
}
