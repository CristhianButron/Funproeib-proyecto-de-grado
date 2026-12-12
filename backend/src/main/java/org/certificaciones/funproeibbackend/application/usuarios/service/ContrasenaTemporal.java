package org.certificaciones.funproeibbackend.application.usuarios.service;

import java.security.SecureRandom;

final class ContrasenaTemporal {

    private static final String ALFABETO = "ABCDEFGHJKMNPQRSTUVWXYZabcdefghjkmnpqrstuvwxyz23456789";
    private static final int LONGITUD = 10;
    private static final SecureRandom ALEATORIO = new SecureRandom();

    private ContrasenaTemporal() {
    }

    static String generar() {
        StringBuilder sb = new StringBuilder(LONGITUD);
        for (int i = 0; i < LONGITUD; i++) {
            sb.append(ALFABETO.charAt(ALEATORIO.nextInt(ALFABETO.length())));
        }
        return sb.toString();
    }
}
