-- Mejoras de la ficha 06: vencimiento y número del reverso del carnet, y corrección de las fotos sin eliminar la cuenta.
-- Se puede ejecutar más de una vez. Necesario antes de desplegar si APP_DDL_AUTO=validate. Requiere la 008.
-- Solo agrega columnas vacías: las cuentas existentes no cambian.
BEGIN;

ALTER TABLE lectura_carnet ADD COLUMN IF NOT EXISTS ci_reverso_leido VARCHAR(250);
ALTER TABLE lectura_carnet ADD COLUMN IF NOT EXISTS vencimiento_leido DATE;

ALTER TABLE usuario ADD COLUMN IF NOT EXISTS motivo_correccion VARCHAR(500);
ALTER TABLE usuario ADD COLUMN IF NOT EXISTS token_correccion VARCHAR(100);
ALTER TABLE usuario ADD COLUMN IF NOT EXISTS token_correccion_expira TIMESTAMP(6);

-- Hibernate las crea con los valores que existían entonces, y no admiten los nuevos (CORRECCION y CORRECCION_CARNET).
ALTER TABLE tiempo_revision DROP CONSTRAINT IF EXISTS tiempo_revision_decision_check;
ALTER TABLE correo_saliente DROP CONSTRAINT IF EXISTS correo_saliente_tipo_check;

COMMIT;
