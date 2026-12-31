package org.certificaciones.funproeibbackend.infrastructure.config;

import lombok.RequiredArgsConstructor;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

// Hibernate limita cada columna a los valores que existían al crear la tabla, y no lo actualiza cuando se agrega uno:
// sin esto, en una base ya creada no se podría pedir la corrección de un carnet.
@Component
@Order(0)
@RequiredArgsConstructor
public class CorreccionCarnetInitializer implements CommandLineRunner {

    private final JdbcTemplate jdbc;

    @Override
    public void run(String... args) {
        permitir("tiempo_revision", "tiempo_revision_decision_check", "CORRECCION");
        permitir("correo_saliente", "correo_saliente_tipo_check", "CORRECCION_CARNET");
    }

    private void permitir(String tabla, String restriccion, String valor) {
        if (Boolean.TRUE.equals(jdbc.queryForObject("SELECT EXISTS (SELECT 1 FROM pg_constraint WHERE conrelid = to_regclass(?) "
                + "AND conname = ? AND pg_get_constraintdef(oid) NOT LIKE '%''' || ? || '''%')", Boolean.class, tabla, restriccion, valor))) {
            jdbc.execute("ALTER TABLE " + tabla + " DROP CONSTRAINT IF EXISTS " + restriccion);
        }
    }
}
