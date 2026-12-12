package org.certificaciones.funproeibbackend.infrastructure.config;

import org.certificaciones.funproeibbackend.domain.model.Usuario;
import org.certificaciones.funproeibbackend.domain.model.enums.Genero;
import org.certificaciones.funproeibbackend.domain.model.enums.NivelEducativo;
import org.certificaciones.funproeibbackend.domain.model.enums.RolUsuario;
import org.certificaciones.funproeibbackend.domain.repository.CiudadRepository;
import org.certificaciones.funproeibbackend.domain.repository.UsuarioRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.core.annotation.Order;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.util.List;

// Siembra cuentas de prueba por rol (admin/evaluador/postulante @funproeib.org, contraseña "<rol>12345"); solo en "local"/"integration" porque son credenciales conocidas y publicadas acá.
@Component
@Order(2)
@Profile({"local", "integration"})
@RequiredArgsConstructor
public class DataInitializer implements CommandLineRunner {

    private final UsuarioRepository usuarioRepository;
    private final CiudadRepository ciudadRepository;
    private final PasswordEncoder passwordEncoder;

    @Override
    public void run(String... args) {
        if (!usuarioRepository.existsByCorreo("admin@funproeib.org")) {
            var ciudadLaPaz = ciudadRepository.findFirstByNombreIgnoreCaseAndPaisNombreIgnoreCase("La Paz", "Bolivia").orElse(null);
            Usuario admin = Usuario.builder()
                    .nombre("Administrador")
                    .apellidoPaterno("Funproeib")
                    .correo("admin@funproeib.org")
                    .contrasenaHash(passwordEncoder.encode("Admin12345#"))
                    .ci("0000000")
                    .rol(RolUsuario.ADMIN)
                    .fechaRegistro(LocalDate.now())
                    .activo(true)
                    .emailVerificado(true)
                    .identidadVerificada(true) // cuenta sembrada por el sistema, no por autoregistro: no necesita carnet
                    .debeCambiarPassword(false)
                    .genero(Genero.PREFIERO_NO_INDICAR)
                    .fechaNacimiento(LocalDate.of(1990, 1, 1))
                    .nivelEducativo(NivelEducativo.MAESTRIA)
                    .ciudad(ciudadLaPaz)
                    .ciudadNacimiento(ciudadLaPaz)
                    .build();
            usuarioRepository.save(admin);
            System.out.println(">>> Usuario ADMIN creado: admin@funproeib.org / Admin12345#");
        }

        if (!usuarioRepository.existsByCorreo("evaluador@funproeib.org")) {
            var ciudadLaPaz = ciudadRepository.findFirstByNombreIgnoreCaseAndPaisNombreIgnoreCase("La Paz", "Bolivia").orElse(null);
            Usuario evaluador = Usuario.builder()
                    .nombre("Evaluador").apellidoPaterno("De Prueba")
                    .correo("evaluador@funproeib.org")
                    .contrasenaHash(passwordEncoder.encode("Evaluador12345#"))
                    .ci("0000001")
                    .rol(RolUsuario.EVALUADOR)
                    .fechaRegistro(LocalDate.now())
                    .activo(true)
                    .emailVerificado(true)
                    .identidadVerificada(true) // cuenta sembrada por el sistema, no por autoregistro: no necesita carnet
                    .debeCambiarPassword(false)
                    .genero(Genero.PREFIERO_NO_INDICAR)
                    .fechaNacimiento(LocalDate.of(1990, 1, 1))
                    .nivelEducativo(NivelEducativo.MAESTRIA)
                    .ciudad(ciudadLaPaz)
                    .ciudadNacimiento(ciudadLaPaz)
                    .build();
            usuarioRepository.save(evaluador);
            System.out.println(">>> Usuario EVALUADOR creado: evaluador@funproeib.org / Evaluador12345#");
        }

        if (!usuarioRepository.existsByCorreo("postulante@funproeib.org")) {
            var ciudadLaPaz = ciudadRepository.findFirstByNombreIgnoreCaseAndPaisNombreIgnoreCase("La Paz", "Bolivia").orElse(null);
            Usuario postulante = Usuario.builder()
                    .nombre("Postulante").apellidoPaterno("De Prueba")
                    .correo("postulante@funproeib.org")
                    .contrasenaHash(passwordEncoder.encode("Postulante12345#"))
                    .ci("0000002")
                    .rol(RolUsuario.POSTULANTE)
                    .fechaRegistro(LocalDate.now())
                    .activo(true)
                    .emailVerificado(true)
                    .identidadVerificada(true) // cuenta de prueba sembrada por el sistema, no espera revisión del Administrador
                    .debeCambiarPassword(false)
                    .genero(Genero.PREFIERO_NO_INDICAR)
                    .fechaNacimiento(LocalDate.of(1998, 6, 15))
                    .nivelEducativo(NivelEducativo.LICENCIATURA)
                    .carreras(List.of("Ciencias de la Educación"))
                    .ciudad(ciudadLaPaz)
                    .ciudadNacimiento(ciudadLaPaz)
                    .build();
            usuarioRepository.save(postulante);
            System.out.println(">>> Usuario POSTULANTE creado: postulante@funproeib.org / Postulante12345#");
        }

        // Backfill: staff ADMIN/EVALUADOR de antes de la verificación de identidad no se autoregistró con carnet, así que no se le pide.
        var staffSinVerificar = usuarioRepository.findByRolIn(List.of(RolUsuario.ADMIN, RolUsuario.EVALUADOR))
                .stream().filter(u -> !Boolean.TRUE.equals(u.getIdentidadVerificada())).toList();
        staffSinVerificar.forEach(u -> u.setIdentidadVerificada(true));
        usuarioRepository.saveAll(staffSinVerificar);
    }
}
