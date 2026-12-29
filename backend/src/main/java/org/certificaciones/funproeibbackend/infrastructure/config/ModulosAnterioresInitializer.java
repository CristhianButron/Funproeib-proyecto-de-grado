package org.certificaciones.funproeibbackend.infrastructure.config;

import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

// Pasa los módulos guardados como simples nombres (programa_modulo) a la tabla modulo. Con APP_DDL_AUTO=update Hibernate crea
// la tabla nueva pero no mueve los datos. Una sola sentencia: o se mueven todos o ninguno, y repetirla no hace nada.
@Component
@Order(0)
@RequiredArgsConstructor
public class ModulosAnterioresInitializer implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(ModulosAnterioresInitializer.class);

    private final JdbcTemplate jdbc;

    @Override
    public void run(String... args) {
        if (!Boolean.TRUE.equals(jdbc.queryForObject("SELECT to_regclass('programa_modulo') IS NOT NULL", Boolean.class))) {
            return;
        }
        int movidos = jdbc.update("""
                WITH anteriores AS (
                    DELETE FROM programa_modulo v
                    WHERE NOT EXISTS (SELECT 1 FROM modulo m WHERE m.id_programa = v.id_programa)
                    RETURNING v.id_programa, v.modulo, v.orden
                )
                INSERT INTO modulo (id_programa, nombre, orden)
                SELECT id_programa, COALESCE(modulo, 'Módulo ' || (orden + 1)), orden FROM anteriores ORDER BY id_programa, orden
                """);
        if (movidos > 0) {
            log.info("{} módulo(s) de programas existentes pasados a la tabla modulo", movidos);
        }
    }
}
