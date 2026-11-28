package pe.edu.utp.ensename;

import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.TestPropertySource;

@ActiveProfiles(value="postgres",inheritProfiles=false)
@Import(VerificacionCorreoTests.Configuracion.class)
@TestPropertySource(inheritProperties=false,inheritLocations=false,properties={
    "spring.datasource.url=jdbc:postgresql://127.0.0.1:55432/ensename",
    "spring.datasource.driver-class-name=org.postgresql.Driver","spring.datasource.username=ensename_test","spring.datasource.password=",
    "spring.sql.init.mode=always","spring.sql.init.schema-locations=classpath:verificacion.sql",
    "ensename.correo.habilitado=true","ensename.correo.url-publica=https://ensename.example",
    "ensename.correo.api-key=valor-ficticio-para-pruebas","ensename.correo.remitente=remitente@example.invalid"})
@EnabledIfEnvironmentVariable(named="RUN_POSTGRES_TESTS",matches="true")
class VerificacionCorreoPostgresTests extends VerificacionCorreoTests {}
