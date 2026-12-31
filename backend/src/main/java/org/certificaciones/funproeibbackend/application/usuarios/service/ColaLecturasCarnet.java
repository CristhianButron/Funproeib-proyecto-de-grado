package org.certificaciones.funproeibbackend.application.usuarios.service;

import lombok.RequiredArgsConstructor;
import org.certificaciones.funproeibbackend.domain.model.DatosCarnet;
import org.certificaciones.funproeibbackend.domain.model.LecturaCarnet;
import org.certificaciones.funproeibbackend.domain.model.Usuario;
import org.certificaciones.funproeibbackend.domain.repository.LecturaCarnetRepository;
import org.certificaciones.funproeibbackend.domain.repository.UsuarioRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

// Lo que se guarda de cada lectura. Cada método es una transacción corta; la lectura en sí ocurre fuera (ver DespachoLecturasCarnet).
@Service
@RequiredArgsConstructor
public class ColaLecturasCarnet {

    // Muy por encima de lo que tarda una lectura: si el servidor se detuvo a la mitad, pasado este rato se vuelve a intentar.
    private static final int MINUTOS_APARTADA = 10;

    private static final Logger log = LoggerFactory.getLogger(ColaLecturasCarnet.class);

    @Value("${app.ocr.verificacion-automatica:true}")
    private boolean verificacionAutomatica;

    private final LecturaCarnetRepository lecturaRepository;
    private final UsuarioRepository usuarioRepository;

    /** Guarda el pedido en la transacción de quien llama. */
    @Transactional
    public void encolar(Long idUsuario) {
        lecturaRepository.save(LecturaCarnet.pendiente(idUsuario, LocalDateTime.now()));
    }

    @Transactional(readOnly = true)
    List<Long> porLeer() {
        return lecturaRepository.buscarPorLeer(LocalDateTime.now());
    }

    /** Se queda con la lectura. Vacío si otro proceso la tomó o si la cuenta ya no existe. */
    @Transactional
    Optional<Usuario> reclamar(Long idUsuario) {
        LocalDateTime ahora = LocalDateTime.now();
        return lecturaRepository.reclamar(idUsuario, ahora, ahora.plusMinutes(MINUTOS_APARTADA)) == 0
                ? Optional.empty() : usuarioRepository.findById(idUsuario);
    }

    /** Si las fotos se reemplazaron mientras se leían, el resultado se descarta: ya hay otra lectura pendiente para las nuevas. */
    @Transactional
    void registrar(Usuario leido, DatosCarnet datos) {
        Optional<Usuario> actual = usuarioRepository.findById(leido.getId())
                .filter(u -> Objects.equals(u.getRutaCarnetAnverso(), leido.getRutaCarnetAnverso())
                        && Objects.equals(u.getRutaCarnetReverso(), leido.getRutaCarnetReverso()));
        if (actual.isEmpty()) {
            return;
        }
        lecturaRepository.findById(leido.getId()).ifPresent(l -> {
            l.registrar(datos, LocalDateTime.now());
            lecturaRepository.save(l);
            verificarSiTodoCoincide(actual.get(), l);
        });
    }

    private void verificarSiTodoCoincide(Usuario usuario, LecturaCarnet lectura) {
        if (verificacionAutomatica && lectura.permiteVerificar(usuario, LocalDate.now()) && usuario.verificarAutomaticamente()) {
            usuarioRepository.save(usuario);
            log.info("Identidad de la cuenta {} verificada automáticamente: todo coincide con el carnet", usuario.getId());
        }
    }

    @Transactional
    void fallar(Long idUsuario) {
        lecturaRepository.findById(idUsuario).ifPresent(l -> {
            l.registrarFallo(LocalDateTime.now());
            lecturaRepository.save(l);
        });
    }
}
