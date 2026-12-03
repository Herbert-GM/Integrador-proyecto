-- Migración aditiva. Ejecutar como propietario antes de publicar esta versión.
-- No asigna administradores ni modifica cuentas existentes.
BEGIN;
CREATE TABLE IF NOT EXISTS dbo.administrador (
 usuario_id BIGINT PRIMARY KEY REFERENCES dbo.usuario(usuario_id)
);
COMMIT;
