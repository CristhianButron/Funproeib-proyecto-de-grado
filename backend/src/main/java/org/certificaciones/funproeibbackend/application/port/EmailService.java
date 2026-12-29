package org.certificaciones.funproeibbackend.application.port;

// El correo sale recién cuando la operación queda guardada; si el envío falla, lo guardado se conserva.
public interface EmailService {

    void enviarVerificacionCuenta(String destinatario, String nombre, String tokenVerificacion, String contrasenaTemporal);

    void enviarRecuperacionPassword(String destinatario, String nombre, String tokenRecuperacion);

    void enviarRechazoIdentidad(String destinatario, String nombre);

    void enviarDecisionPostulacion(String destinatario, String nombre, String nombrePrograma, boolean aceptada);

    void enviarCuentaCreadaPorAdmin(String destinatario, String nombre, String contrasenaTemporal);
}
