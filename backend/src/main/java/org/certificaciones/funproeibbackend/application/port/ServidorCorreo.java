package org.certificaciones.funproeibbackend.application.port;

// El servicio externo que entrega los correos.
public interface ServidorCorreo {

    /** Falso si el envío está desactivado o sin configurar: entonces los correos solo se simulan. */
    boolean habilitado();

    /** Lanza una excepción si el servicio no lo aceptó. */
    void enviar(String destinatario, String asunto, String cuerpo);
}
