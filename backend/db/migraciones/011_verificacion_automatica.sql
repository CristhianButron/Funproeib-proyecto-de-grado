-- Ficha 06: verificación automática de la identidad cuando todo coincide con el carnet.
-- Se puede ejecutar más de una vez. Necesario antes de desplegar si APP_DDL_AUTO=validate.
-- Las cuentas existentes quedan como revisadas por una persona.
BEGIN;

ALTER TABLE usuario ADD COLUMN IF NOT EXISTS verificada_automaticamente BOOLEAN NOT NULL DEFAULT FALSE;
ALTER TABLE usuario ADD COLUMN IF NOT EXISTS exige_revision_manual BOOLEAN NOT NULL DEFAULT FALSE;

COMMIT;
