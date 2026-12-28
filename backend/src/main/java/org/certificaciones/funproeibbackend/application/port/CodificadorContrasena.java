package org.certificaciones.funproeibbackend.application.port;

public interface CodificadorContrasena {

    String codificar(String contrasena);

    boolean coincide(String contrasena, String hash);
}
