-- Aplicar como propietario antes de EMAIL_VERIFICACION=true. No altera cuentas existentes.
BEGIN;
CREATE TABLE IF NOT EXISTS dbo.registropendiente (
 correo VARCHAR(254) PRIMARY KEY,
 nombre VARCHAR(120) NOT NULL,
 password_hash VARCHAR(255) NOT NULL,
 token_hash CHAR(64) NOT NULL UNIQUE,
 expira TIMESTAMPTZ NOT NULL,
 ultimo_envio TIMESTAMPTZ NOT NULL,
 ventana_inicio TIMESTAMPTZ NOT NULL,
 envios INTEGER NOT NULL CHECK (envios BETWEEN 1 AND 5)
);
CREATE INDEX IF NOT EXISTS ix_registropendiente_expira ON dbo.registropendiente(expira);
COMMIT;
