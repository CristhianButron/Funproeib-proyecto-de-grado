package org.certificaciones.funproeibbackend.infrastructure.security;

import org.certificaciones.funproeibbackend.application.port.CodificadorContrasena;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class CodificadorContrasenaSpring implements CodificadorContrasena {

    private final PasswordEncoder passwordEncoder;

    @Override
    public String codificar(String contrasena) {
        return passwordEncoder.encode(contrasena);
    }

    @Override
    public boolean coincide(String contrasena, String hash) {
        return passwordEncoder.matches(contrasena, hash);
    }
}
