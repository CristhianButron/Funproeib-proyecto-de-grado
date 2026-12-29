-- Tipos de respuesta, opciones, rangos y condiciones en las preguntas de postulación.
-- Ejecutar una vez en producción ANTES de desplegar esta versión si APP_DDL_AUTO=validate.
-- Con APP_DDL_AUTO=update las columnas se crean solas y este script no hace falta.
-- Las preguntas existentes quedan como texto obligatorio y sus respuestas no se tocan.
ALTER TABLE pregunta_postulacion
    ADD COLUMN IF NOT EXISTS tipo                  VARCHAR(20)  NOT NULL DEFAULT 'TEXTO',
    ADD COLUMN IF NOT EXISTS obligatoria           BOOLEAN      NOT NULL DEFAULT TRUE,
    ADD COLUMN IF NOT EXISTS minimo                VARCHAR(30),
    ADD COLUMN IF NOT EXISTS maximo                VARCHAR(30),
    ADD COLUMN IF NOT EXISTS id_pregunta_condicion BIGINT REFERENCES pregunta_postulacion (id_pregunta),
    ADD COLUMN IF NOT EXISTS valor_condicion       VARCHAR(255);

CREATE TABLE IF NOT EXISTS pregunta_opcion (
    id_pregunta BIGINT       NOT NULL REFERENCES pregunta_postulacion (id_pregunta),
    orden       INTEGER      NOT NULL,
    opcion      VARCHAR(255) NOT NULL,
    PRIMARY KEY (id_pregunta, orden)
);
