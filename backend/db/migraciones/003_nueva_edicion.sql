-- Ficha 03: guarda de qué programa se copió cada edición. Los programas existentes quedan sin origen.
-- Se puede ejecutar más de una vez. Necesario antes de desplegar si APP_DDL_AUTO=validate.
BEGIN;

ALTER TABLE programa ADD COLUMN IF NOT EXISTS id_programa_origen BIGINT REFERENCES programa (id_programa);

COMMIT;
