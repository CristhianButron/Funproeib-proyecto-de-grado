package org.certificaciones.funproeibbackend.application.correos.service;

import lombok.RequiredArgsConstructor;
import org.certificaciones.funproeibbackend.application.comun.dto.PageResponse;
import org.certificaciones.funproeibbackend.application.correos.dto.CorreoResponse;
import org.certificaciones.funproeibbackend.application.correos.dto.NuevoCorreo;
import org.certificaciones.funproeibbackend.application.correos.usecase.CorreoService;
import org.certificaciones.funproeibbackend.application.port.ServidorCorreo;
import org.certificaciones.funproeibbackend.domain.exception.ResourceNotFoundException;
import org.certificaciones.funproeibbackend.domain.model.CorreoSaliente;
import org.certificaciones.funproeibbackend.domain.model.enums.EstadoCorreo;
import org.certificaciones.funproeibbackend.domain.repository.CorreoSalienteRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

// Lo que se guarda de cada correo. Cada método es una transacción corta; el envío en sí ocurre fuera (ver DespachoCorreos).
@Service
@RequiredArgsConstructor
public class BandejaCorreos implements CorreoService {

    private static final Logger log = LoggerFactory.getLogger(BandejaCorreos.class);
    // Muy por encima de los tiempos máximos de SMTP: pasado este rato, el proceso que lo enviaba ya no existe.
    private static final int MINUTOS_INTERRUMPIDO = 15;

    private final CorreoSalienteRepository correoRepository;
    private final ServidorCorreo servidorCorreo;

    /** Guarda el correo en la transacción de quien llama. Devuelve su id si queda por enviar. */
    @Transactional
    public Optional<Long> encolar(NuevoCorreo nuevo) {
        if (nuevo.clave() != null && correoRepository.existsByClave(nuevo.clave())) {
            return Optional.empty();
        }
        boolean real = servidorCorreo.habilitado();
        LocalDateTime ahora = LocalDateTime.now();
        correoRepository.reemplazarPendientes(nuevo.destinatario(), nuevo.grupo());
        CorreoSaliente guardado = correoRepository.save(CorreoSaliente.builder()
                .tipo(nuevo.tipo())
                .destinatario(nuevo.destinatario())
                .asunto(nuevo.asunto())
                .cuerpo(real ? nuevo.cuerpo() : null)
                .grupo(nuevo.grupo())
                .clave(nuevo.clave())
                .vence(nuevo.vence())
                .estado(real ? EstadoCorreo.PENDIENTE : EstadoCorreo.SIMULADO)
                .creado(ahora)
                .proximoIntento(real ? ahora : null)
                .build());
        if (!real) {
            log.info("[EMAIL SIMULADO - app.mail.enabled=false o SMTP no configurado] Para: {} | Asunto: {}\n{}",
                    nuevo.destinatario(), nuevo.asunto(), nuevo.cuerpo());
            return Optional.empty();
        }
        return Optional.of(guardado.getId());
    }

    /** Se queda con el correo para enviarlo. Vacío si otro proceso lo tomó, si ya salió o si venció. */
    @Transactional
    Optional<CorreoSaliente> reclamar(Long id) {
        LocalDateTime ahora = LocalDateTime.now();
        if (correoRepository.reclamar(id, ahora) == 0) {
            return Optional.empty();
        }
        CorreoSaliente correo = correoRepository.findById(id).orElseThrow();
        if (correo.haVencido(ahora)) {
            correo.vencer();
            correoRepository.save(correo);
            return Optional.empty();
        }
        return Optional.of(correo);
    }

    @Transactional
    void confirmar(Long id) {
        correoRepository.findById(id).ifPresent(c -> {
            c.confirmarEnvio(LocalDateTime.now());
            correoRepository.save(c);
        });
    }

    @Transactional
    void fallar(Long id, String motivo) {
        correoRepository.findById(id).ifPresent(c -> {
            c.registrarFallo(motivo, LocalDateTime.now());
            correoRepository.save(c);
        });
    }

    /** Cierra los envíos cortados y los vencidos, y devuelve los que toca enviar ahora. */
    @Transactional
    List<Long> prepararPasada(int maximo) {
        LocalDateTime ahora = LocalDateTime.now();
        List<CorreoSaliente> cortados = correoRepository.findByEstadoAndUltimoIntentoBefore(
                EstadoCorreo.ENVIANDO, ahora.minusMinutes(MINUTOS_INTERRUMPIDO));
        cortados.forEach(CorreoSaliente::interrumpir);
        correoRepository.saveAll(cortados);
        correoRepository.limpiarVencidos(ahora);
        return correoRepository.buscarPorEnviar(ahora, maximo);
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<CorreoResponse> listar(EstadoCorreo estado, int pagina, int tamano) {
        return PageResponse.de(correoRepository.buscarPaginado(estado, Math.max(pagina, 0), Math.min(Math.max(tamano, 1), 100))
                .map(CorreoResponse::de));
    }

    @Override
    @Transactional(readOnly = true)
    public Map<EstadoCorreo, Long> resumen() {
        Map<EstadoCorreo, Long> cantidades = new EnumMap<>(EstadoCorreo.class);
        for (EstadoCorreo estado : EstadoCorreo.values()) {
            cantidades.put(estado, 0L);
        }
        correoRepository.contarPorEstado().forEach(fila -> cantidades.put((EstadoCorreo) fila[0], (Long) fila[1]));
        return cantidades;
    }

    /** Lo deja pendiente: sale en la siguiente pasada, en menos de un minuto. */
    @Override
    @Transactional
    public CorreoResponse reintentar(Long id) {
        CorreoSaliente correo = correoRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Correo no encontrado con id: " + id));
        correo.reintentar(LocalDateTime.now());
        return CorreoResponse.de(correoRepository.save(correo));
    }
}
