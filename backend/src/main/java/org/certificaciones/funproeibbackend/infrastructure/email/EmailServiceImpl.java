package org.certificaciones.funproeibbackend.infrastructure.email;

import org.certificaciones.funproeibbackend.application.correos.dto.NuevoCorreo;
import org.certificaciones.funproeibbackend.application.correos.service.BandejaCorreos;
import org.certificaciones.funproeibbackend.application.correos.service.DespachoCorreos;
import org.certificaciones.funproeibbackend.application.port.EmailService;
import org.certificaciones.funproeibbackend.domain.model.enums.TipoCorreo;
import org.certificaciones.funproeibbackend.infrastructure.transaction.TransaccionActual;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.task.TaskExecutor;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.stream.Collectors;

// Redacta cada correo y lo deja en la bandeja; al confirmarse la operación intenta enviarlo enseguida, sin hacer esperar a la persona.
@Service
public class EmailServiceImpl implements EmailService {

    private final BandejaCorreos bandeja;
    private final DespachoCorreos despacho;
    private final TaskExecutor ejecutor;
    private final String frontendUrl;

    public EmailServiceImpl(
            BandejaCorreos bandeja,
            DespachoCorreos despacho,
            @Qualifier("applicationTaskExecutor") TaskExecutor ejecutor,
            @Value("${app.frontend.url:http://localhost:4200}") String frontendUrl) {
        this.bandeja = bandeja;
        this.despacho = despacho;
        this.ejecutor = ejecutor;
        this.frontendUrl = frontendUrl;
    }

    @Override
    public void enviarVerificacionCuenta(String destinatario, String nombre, String tokenVerificacion, String contrasenaTemporal) {
        String enlace = frontendUrl + "/verificar-correo?token=" + tokenVerificacion;
        String asunto = "Verifica tu cuenta - FUNPROEIB ANDES";
        String cuerpo = """
                Hola %s,

                Gracias por registrarte en el sistema de FUNPROEIB ANDES.

                Para activar tu cuenta, verifica tu correo electrónico ingresando al siguiente enlace:
                %s

                Tu contraseña temporal es: %s

                Una vez verificada tu cuenta, inicia sesión con esta contraseña; el sistema te pedirá
                que la cambies por una nueva en tu primer ingreso.

                Este enlace vence en 24 horas.
                """.formatted(nombre, enlace, contrasenaTemporal);

        encolar(new NuevoCorreo(TipoCorreo.VERIFICACION_CUENTA, destinatario, asunto, cuerpo, TipoCorreo.VERIFICACION_CUENTA.name(), null, LocalDateTime.now().plusHours(24)));
    }

    @Override
    public void enviarRecuperacionPassword(String destinatario, String nombre, String tokenRecuperacion) {
        String enlace = frontendUrl + "/restablecer-password?token=" + tokenRecuperacion;
        String asunto = "Recupera tu contraseña - FUNPROEIB ANDES";
        String cuerpo = """
                Hola %s,

                Recibimos una solicitud para restablecer tu contraseña en el sistema de FUNPROEIB ANDES.

                Si fuiste tú, ingresa al siguiente enlace para definir una nueva contraseña:
                %s

                Este enlace vence en 1 hora. Si no solicitaste este cambio, puedes ignorar este correo:
                tu contraseña actual seguirá funcionando con normalidad.
                """.formatted(nombre, enlace);

        encolar(new NuevoCorreo(TipoCorreo.RECUPERACION_CONTRASENA, destinatario, asunto, cuerpo, TipoCorreo.RECUPERACION_CONTRASENA.name(), null, LocalDateTime.now().plusHours(1)));
    }

    @Override
    public void enviarCuentaCreadaPorAdmin(String destinatario, String nombre, String contrasenaTemporal) {
        String asunto = "Se creó tu cuenta - FUNPROEIB ANDES";
        String cuerpo = """
                Hola %s,

                Un administrador creó una cuenta para vos en el sistema de FUNPROEIB ANDES.

                Tu contraseña temporal es: %s

                Inicia sesión con tu correo y esta contraseña; el sistema te pedirá que la
                cambies por una nueva en tu primer ingreso.
                """.formatted(nombre, contrasenaTemporal);

        encolar(new NuevoCorreo(TipoCorreo.CUENTA_CREADA, destinatario, asunto, cuerpo, TipoCorreo.CUENTA_CREADA.name(), null, LocalDateTime.now().plusDays(7)));
    }

    @Override
    public void enviarRechazoIdentidad(String destinatario, String nombre) {
        String asunto = "Tu cuenta fue dada de baja - FUNPROEIB ANDES";
        String cuerpo = """
                Hola %s,

                Al revisar los documentos de identidad que cargaste en tu postulación,
                no pudimos verificar que correspondan a un carnet de identidad válido.

                Por este motivo, y por tratarse de un intento de falsificación de
                identidad, tu cuenta y tu postulación fueron dadas de baja del sistema
                de FUNPROEIB ANDES.

                Si consideras que esto es un error, puedes contactarte con el equipo de
                FUNPROEIB ANDES para aclararlo.
                """.formatted(nombre);

        encolar(new NuevoCorreo(TipoCorreo.RECHAZO_IDENTIDAD, destinatario, asunto, cuerpo, TipoCorreo.RECHAZO_IDENTIDAD.name(), null, null));
    }

    @Override
    public void enviarCorreccionCarnet(String destinatario, String nombre, String motivo, String tokenCorreccion, LocalDateTime vence) {
        String asunto = "Corrige las fotos de tu carnet - FUNPROEIB ANDES";
        String cuerpo = """
                Hola %s,

                Revisamos las fotos de tu carnet de identidad y necesitamos que las subas de nuevo.
                Tu cuenta sigue registrada: no tienes que volver a llenar tus datos.

                Motivo:
                %s

                Sube las fotos corregidas en este enlace:
                %s/corregir-carnet?token=%s

                El enlace vence el %s y solo se puede usar una vez.
                """.formatted(nombre, motivo, frontendUrl, tokenCorreccion, vence.format(DateTimeFormatter.ofPattern("dd/MM/yyyy")));

        encolar(new NuevoCorreo(TipoCorreo.CORRECCION_CARNET, destinatario, asunto, cuerpo, TipoCorreo.CORRECCION_CARNET.name(), null, vence));
    }

    @Override
    public void enviarDecisionPostulacion(String destinatario, String nombre, String nombrePrograma, boolean aceptada) {
        String asunto = "Resultado de tu postulación - FUNPROEIB ANDES";
        String decision = aceptada
                ? "¡Felicidades! Tu postulación fue ACEPTADA."
                : "Tu postulación no fue aceptada en esta ocasión. Agradecemos tu interés y el tiempo que le dedicaste.";
        String cuerpo = """
                Hola %s,

                Ya hay una decisión sobre tu postulación al programa "%s".

                %s

                Puedes verlo también en "Mis postulaciones", dentro del portal:
                %s/portal/mis-postulaciones
                """.formatted(nombre, nombrePrograma, decision, frontendUrl);

        encolar(new NuevoCorreo(TipoCorreo.RESULTADO_POSTULACION, destinatario, asunto, cuerpo, "RESULTADO:" + nombrePrograma, null, null));
    }

    @Override
    public void enviarRecordatorioPostulacion(String destinatario, String nombre, String nombrePrograma, LocalDate fechaInicio,
                                              List<String> faltantes, String clave) {
        String asunto = "Tu postulación está incompleta - FUNPROEIB ANDES";
        String cuerpo = """
                Hola %s,

                Tu postulación al programa "%s" todavía está incompleta. El programa inicia el %s.

                Te falta:
                %s

                Puedes completarla en "Mis postulaciones", dentro del portal:
                %s/portal/mis-postulaciones
                """.formatted(nombre, nombrePrograma, fechaInicio.format(DateTimeFormatter.ofPattern("dd/MM/yyyy")),
                faltantes.stream().map(f -> "- " + f).collect(Collectors.joining("\n")), frontendUrl);

        encolar(new NuevoCorreo(TipoCorreo.RECORDATORIO, destinatario, asunto, cuerpo, "RECORDATORIO:" + nombrePrograma, clave,
                fechaInicio.atStartOfDay()));
    }

    @Override
    public void enviarDocumentoObservado(String destinatario, String nombre, String nombrePrograma, String nombreDocumento, String motivo,
                                         Long idPostulacion, Long idDocumento) {
        String asunto = "Debes corregir un documento - FUNPROEIB ANDES";
        String cuerpo = """
                Hola %s,

                Revisamos el documento "%s" de tu postulación al programa "%s" y necesitamos que lo corrijas.

                Motivo:
                %s

                Sube la versión corregida desde el portal:
                %s/portal/mis-postulaciones/%d
                """.formatted(nombre, nombreDocumento, nombrePrograma, motivo, frontendUrl, idPostulacion);

        encolar(new NuevoCorreo(TipoCorreo.DOCUMENTO_OBSERVADO, destinatario, asunto, cuerpo, "DOCUMENTO_OBSERVADO:" + idDocumento, null, null));
    }

    private void encolar(NuevoCorreo correo) {
        bandeja.encolar(correo).ifPresent(id ->
                TransaccionActual.alConfirmar("enviar el correo " + id, () -> ejecutor.execute(() -> despacho.despachar(id))));
    }
}
