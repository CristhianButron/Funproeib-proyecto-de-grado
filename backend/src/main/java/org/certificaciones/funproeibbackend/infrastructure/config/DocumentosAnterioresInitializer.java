package org.certificaciones.funproeibbackend.infrastructure.config;

import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

// Hace en los datos lo mismo que db/migraciones/006: con APP_DDL_AUTO=update Hibernate crea las tablas, pero no pasa lo existente
// a versiones ni actualiza restricciones. Todo o nada, y repetirlo no hace nada.
@Component
@Order(0)
@RequiredArgsConstructor
public class DocumentosAnterioresInitializer implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DocumentosAnterioresInitializer.class);

    private final JdbcTemplate jdbc;

    @Override
    @Transactional
    public void run(String... args) {
        permitirAvisoDeObservado();
        if (existe("SELECT EXISTS (SELECT 1 FROM information_schema.columns WHERE table_schema = current_schema() "
                + "AND table_name = 'documento' AND column_name = 'verificado')")) {
            pasarAVersiones();
        }
        jdbc.execute("CREATE UNIQUE INDEX IF NOT EXISTS uk_documento_requisito ON documento (id_postulacion, id_req_doc)");
    }

    // Hibernate limita la columna a los tipos que existían al crear la tabla, y no lo actualiza cuando se agrega uno.
    private void permitirAvisoDeObservado() {
        if (existe("SELECT EXISTS (SELECT 1 FROM pg_constraint WHERE conrelid = 'correo_saliente'::regclass "
                + "AND conname = 'correo_saliente_tipo_check' AND pg_get_constraintdef(oid) NOT LIKE '%DOCUMENTO_OBSERVADO%')")) {
            jdbc.execute("ALTER TABLE correo_saliente DROP CONSTRAINT correo_saliente_tipo_check");
        }
    }

    // Antes se podían cargar varios documentos para un mismo requisito: se unen en el último, en orden de carga.
    private void pasarAVersiones() {
        int creadas = jdbc.update("""
                INSERT INTO documento_version (id_documento, numero, ruta_archivo, tipo, fecha_carga, estado)
                SELECT MAX(d.id_documento) OVER (PARTITION BY d.id_postulacion, d.id_req_doc),
                       ROW_NUMBER() OVER (PARTITION BY d.id_postulacion, d.id_req_doc ORDER BY d.id_documento),
                       d.ruta_archivo, d.tipo, d.fecha_carga, CASE WHEN d.verificado THEN 'APROBADO' ELSE 'PENDIENTE' END
                FROM documento d
                WHERE NOT EXISTS (SELECT 1 FROM documento_version v WHERE v.id_documento = d.id_documento)
                """);
        if (creadas == 0) {
            return;
        }
        jdbc.update("DELETE FROM documento d WHERE NOT EXISTS (SELECT 1 FROM documento_version v WHERE v.id_documento = d.id_documento)");
        jdbc.update("""
                UPDATE documento d SET estado = v.estado
                FROM documento_version v
                WHERE v.id_documento = d.id_documento AND v.estado <> d.estado
                  AND v.numero = (SELECT MAX(u.numero) FROM documento_version u WHERE u.id_documento = d.id_documento)
                """);
        log.info("{} documento(s) existentes pasados a versiones", creadas);
    }

    private boolean existe(String consulta) {
        return Boolean.TRUE.equals(jdbc.queryForObject(consulta, Boolean.class));
    }
}
