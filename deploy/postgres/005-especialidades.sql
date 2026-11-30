-- Catálogo ampliado; conserva las especialidades e identificadores existentes.
INSERT INTO dbo.especialidad(nombre) VALUES
 ('Inglés'),('Administración'),('Contabilidad'),('Economía'),
 ('Marketing'),('Estadística'),('Comunicación')
ON CONFLICT (nombre) DO NOTHING;
