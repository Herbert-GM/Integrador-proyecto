-- Alternativa SQL Server, ejecutar como propietario solo al habilitar la verificación.
IF OBJECT_ID('dbo.RegistroPendiente','U') IS NULL
BEGIN
 CREATE TABLE dbo.RegistroPendiente (
  correo VARCHAR(254) PRIMARY KEY, nombre NVARCHAR(120) NOT NULL,
  password_hash VARCHAR(255) NOT NULL, token_hash CHAR(64) NOT NULL UNIQUE,
  expira DATETIMEOFFSET NOT NULL, ultimo_envio DATETIMEOFFSET NOT NULL,
  ventana_inicio DATETIMEOFFSET NOT NULL, envios INT NOT NULL CHECK(envios BETWEEN 1 AND 5)
 );
 CREATE INDEX ix_registropendiente_expira ON dbo.RegistroPendiente(expira);
END;
-- El administrador concede CRUD únicamente sobre esta tabla al usuario de aplicación autorizado.
