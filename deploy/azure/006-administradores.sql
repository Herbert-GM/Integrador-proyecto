-- Alternativa SQL Server: ejecutar con una identidad de preparación autorizada.
-- La asignación de administradores se realiza separadamente por el propietario.
IF OBJECT_ID('dbo.Administrador','U') IS NULL
    CREATE TABLE dbo.Administrador(usuario_id BIGINT PRIMARY KEY REFERENCES dbo.Usuario(usuario_id));
-- Conceder SELECT en esta tabla al usuario limitado que ejecuta la aplicación.
