-- Usuario limitado del despliegue vigente. No concede acceso a otras tablas ni DDL.
GRANT SELECT,INSERT,UPDATE,DELETE ON dbo.registropendiente TO ensename_runtime;
