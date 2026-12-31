package org.certificaciones.funproeibbackend.application.port;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

// El correo se guarda junto con la operación y sale recién cuando esta se confirma; si el envío falla, se reintenta solo.
public interface EmailService {

    void enviarVerificacionCuenta(String destinatario, String nombre, String tokenVerificacion, String contrasenaTemporal);

    void enviarRecuperacionPassword(String destinatario, String nombre, String tokenRecuperacion);

    void enviarRechazoIdentidad(String destinatario, String nombre);

    void enviarCorreccionCarnet(String destinatario, String nombre, String motivo, String tokenCorreccion, LocalDateTime vence);

    void enviarDecisionPostulacion(String destinatario, String nombre, String nombrePrograma, boolean aceptada);

    /** La clave identifica el aviso: con una ya usada no se envía otra vez. */
    void enviarRecordatorioPostulacion(String destinatario, String nombre, String nombrePrograma, LocalDate fechaInicio,
                                       List<String> faltantes, String clave);

    void enviarDocumentoObservado(String destinatario, String nombre, String nombrePrograma, String nombreDocumento, String motivo,
                                  Long idPostulacion, Long idDocumento);

    void enviarCuentaCreadaPorAdmin(String destinatario, String nombre, String contrasenaTemporal);
}
