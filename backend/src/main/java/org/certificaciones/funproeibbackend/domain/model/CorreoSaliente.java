package org.certificaciones.funproeibbackend.domain.model;

import jakarta.persistence.*;
import lombok.*;
import org.certificaciones.funproeibbackend.domain.exception.BusinessException;
import org.certificaciones.funproeibbackend.domain.model.enums.EstadoCorreo;
import org.certificaciones.funproeibbackend.domain.model.enums.TipoCorreo;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;

// Correo guardado junto con la operación que lo origina: si el servicio de correo falla, no se pierde y se reintenta.
@Entity
@Table(name = "correo_saliente", indexes = @Index(name = "idx_correo_pendiente", columnList = "estado, proximo_intento"))
@Getter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CorreoSaliente {

    // Espera después de cada intento fallido: en total, casi un día.
    private static final List<Duration> ESPERAS = List.of(Duration.ofMinutes(1), Duration.ofMinutes(5), Duration.ofMinutes(15),
            Duration.ofHours(1), Duration.ofHours(3), Duration.ofHours(6), Duration.ofHours(12));
    private static final int ERROR_MAXIMO = 500;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_correo")
    private Long id;

    @Enumerated(EnumType.STRING)
    @Column(name = "tipo", nullable = false, length = 30, columnDefinition = "varchar(30) not null")
    private TipoCorreo tipo;

    @Column(name = "destinatario", nullable = false, length = 255)
    private String destinatario;

    @Column(name = "asunto", nullable = false, length = 255)
    private String asunto;

    // Puede llevar un enlace de acceso o una contraseña temporal: se borra apenas deja de hacer falta para enviarlo.
    @Column(name = "cuerpo", columnDefinition = "TEXT")
    private String cuerpo;

    // Dos correos del mismo grupo y destinatario hablan de lo mismo: el nuevo reemplaza al que siga pendiente.
    @Column(name = "grupo", nullable = false, length = 255)
    private String grupo;

    // Solo en avisos que deben salir una única vez, como los recordatorios.
    @Column(name = "clave", unique = true, length = 100)
    private String clave;

    @Enumerated(EnumType.STRING)
    @Column(name = "estado", nullable = false, length = 20, columnDefinition = "varchar(20) not null")
    private EstadoCorreo estado;

    @Column(name = "intentos", nullable = false)
    private int intentos;

    @Column(name = "creado", nullable = false)
    private LocalDateTime creado;

    @Column(name = "ultimo_intento")
    private LocalDateTime ultimoIntento;

    @Column(name = "proximo_intento")
    private LocalDateTime proximoIntento;

    @Column(name = "enviado")
    private LocalDateTime enviado;

    // Pasada esta fecha ya no sirve (enlace vencido, plazo cumplido). Null = no vence.
    @Column(name = "vence")
    private LocalDateTime vence;

    @Column(name = "error", length = ERROR_MAXIMO)
    private String error;

    public void confirmarEnvio(LocalDateTime ahora) {
        estado = EstadoCorreo.ENVIADO;
        enviado = ahora;
        proximoIntento = null;
        error = null;
        cuerpo = null;
    }

    /** Programa el siguiente intento, o lo da por fallido si ya no quedan o si para entonces habrá vencido. */
    public void registrarFallo(String motivo, LocalDateTime ahora) {
        error = recortar(motivo);
        LocalDateTime siguiente = intentos > ESPERAS.size() ? null : ahora.plus(ESPERAS.get(Math.max(intentos, 1) - 1));
        if (siguiente == null || (vence != null && !siguiente.isBefore(vence))) {
            estado = EstadoCorreo.FALLIDO;
            proximoIntento = null;
        } else {
            estado = EstadoCorreo.PENDIENTE;
            proximoIntento = siguiente;
        }
    }

    public void vencer() {
        darPorFallido("Venció antes de poder enviarse");
        cuerpo = null;
    }

    /** El sistema se detuvo durante el envío: reintentarlo solo podría duplicarlo, así que decide una persona. */
    public void interrumpir() {
        darPorFallido("El envío se interrumpió y no se sabe si llegó: confirma con la persona antes de reintentar");
    }

    private void darPorFallido(String motivo) {
        estado = EstadoCorreo.FALLIDO;
        proximoIntento = null;
        error = motivo;
    }

    public void reintentar(LocalDateTime ahora) {
        if (!puedeReintentarse(ahora)) {
            throw new BusinessException("Este correo no se puede reintentar: no está fallido o ya venció");
        }
        estado = EstadoCorreo.PENDIENTE;
        intentos = 0;
        proximoIntento = ahora;
    }

    public boolean puedeReintentarse(LocalDateTime ahora) {
        return estado == EstadoCorreo.FALLIDO && cuerpo != null && !haVencido(ahora);
    }

    public boolean haVencido(LocalDateTime ahora) {
        return vence != null && !ahora.isBefore(vence);
    }

    private static String recortar(String texto) {
        return texto == null || texto.length() <= ERROR_MAXIMO ? texto : texto.substring(0, ERROR_MAXIMO);
    }
}
