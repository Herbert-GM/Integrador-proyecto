package pe.edu.utp.ensename;

import java.util.UUID;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.annotation.Transactional;
import pe.edu.utp.ensename.repository.CuentaRepository;
import static org.assertj.core.api.Assertions.*;
import static org.hamcrest.Matchers.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.*;
import static org.springframework.security.test.web.servlet.response.SecurityMockMvcResultMatchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("sqlserver")
@TestPropertySource(properties={"spring.datasource.url=jdbc:h2:mem:administracion;MODE=MSSQLServer;DB_CLOSE_DELAY=-1",
    "spring.datasource.driver-class-name=org.h2.Driver","spring.datasource.username=sa","spring.datasource.password="})
@Sql("/cuentas.sql")
@Transactional
class AdministracionTests {
    @Autowired MockMvc mvc;
    @Autowired CuentaRepository repo;
    @Autowired PasswordEncoder encoder;
    @Autowired JdbcTemplate jdbc;
    private String admin,estudiante;
    private long adminId,estudianteId;
    private static final String CLAVE="Prueba de roles segura 2026!";
    @BeforeEach void preparar(){
        admin=UUID.randomUUID()+"@example.invalid";estudiante=UUID.randomUUID()+"@example.invalid";
        repo.registrar("Administrador temporal",admin,encoder.encode(CLAVE));
        repo.registrar("Estudiante temporal",estudiante,encoder.encode(CLAVE));
        adminId=repo.cuenta(admin).orElseThrow().id();estudianteId=repo.cuenta(estudiante).orElseThrow().id();
        jdbc.update("INSERT INTO dbo.Administrador(usuario_id) VALUES(?)",adminId);
    }
    private MockHttpSession ingresar(String correo) throws Exception {
        return (MockHttpSession)mvc.perform(post("/ingresar").with(csrf()).param("correo",correo).param("clave",CLAVE))
            .andExpect(authenticated().withUsername(correo)).andReturn().getRequest().getSession(false);
    }
    @Test void rolesSeCarganDeLaBaseYPanelRenderizaSinHashes() throws Exception {
        var sesion=ingresar(admin);
        mvc.perform(get("/admin/cuentas").session(sesion)).andExpect(status().isOk()).andExpect(view().name("admin/cuentas"))
            .andExpect(content().string(containsString("Cuenta protegida")))
            .andExpect(content().string(containsString(estudiante)))
            .andExpect(content().string(not(containsString(repo.cuenta(admin).orElseThrow().hash()))))
            .andExpect(content().string(not(containsString("password_hash"))));
        mvc.perform(get("/mi-perfil").session(sesion)).andExpect(status().isOk());
        mvc.perform(get("/admin").session(sesion)).andExpect(redirectedUrl("/admin/cuentas"));
    }
    @Test void anonimoYEstudianteNoAccedenNiCambianCuentas() throws Exception {
        mvc.perform(get("/admin/cuentas")).andExpect(status().is3xxRedirection());
        var sesion=ingresar(estudiante);
        mvc.perform(get("/admin/cuentas").session(sesion)).andExpect(status().isForbidden());
        mvc.perform(post("/admin/cuentas/"+estudianteId+"/estado").session(sesion).with(csrf()).param("habilitado","false"))
            .andExpect(status().isForbidden());
        mvc.perform(get("/mi-perfil").session(sesion)).andExpect(content().string(not(containsString("href=\"/admin/cuentas\""))));
        assertThat(repo.cuenta(estudiante).orElseThrow().habilitado()).isTrue();
    }
    @Test void registroIgnoraIntentosDeElegirRol() throws Exception {
        String nuevo=UUID.randomUUID()+"@example.invalid";
        mvc.perform(post("/registro").with(csrf()).param("nombre","Registro común").param("correo",nuevo).param("clave",CLAVE)
            .param("rol","ADMINISTRADOR").param("administrador","true")).andExpect(redirectedUrl("/ingresar?registrado"));
        assertThat(repo.cuenta(nuevo).orElseThrow().administrador()).isFalse();
        mvc.perform(get("/admin/cuentas").session(ingresar(nuevo))).andExpect(status().isForbidden());
    }
    @Test void bloqueoImpideLoginYSesionesAbiertasYOcultaPerfilSinBorrarDatos() throws Exception {
        repo.guardar(estudianteId,"Orientación temporal","51900000001",java.util.Set.of(1),true);
        repo.activar(estudianteId,java.time.Instant.now());
        var sesionEstudiante=ingresar(estudiante);var sesionAdmin=ingresar(admin);
        mvc.perform(post("/admin/cuentas/"+estudianteId+"/estado").session(sesionAdmin).with(csrf()).param("habilitado","false"))
            .andExpect(redirectedUrl("/admin/cuentas?actualizado"));
        mvc.perform(post("/ingresar").with(csrf()).param("correo",estudiante).param("clave",CLAVE)).andExpect(unauthenticated());
        mvc.perform(get("/mi-perfil").session(sesionEstudiante)).andExpect(status().isForbidden());
        mvc.perform(post("/suscripcion/activar").session(sesionEstudiante).with(csrf())).andExpect(status().isForbidden());
        mvc.perform(get("/orientadores/"+estudianteId)).andExpect(status().isNotFound());
        assertThat(repo.buscarPorId(estudianteId).orElseThrow().descripcion()).isEqualTo("Orientación temporal");
        mvc.perform(post("/admin/cuentas/"+estudianteId+"/estado").session(sesionAdmin).with(csrf()).param("habilitado","true"))
            .andExpect(status().is3xxRedirection());
        mvc.perform(get("/orientadores/"+estudianteId)).andExpect(status().isOk());
        ingresar(estudiante);
    }
    @Test void csrfYParametrosInvalidosNoCambianEstado() throws Exception {
        var sesion=ingresar(admin);String ruta="/admin/cuentas/"+estudianteId+"/estado";
        mvc.perform(post(ruta).session(sesion).param("habilitado","false")).andExpect(status().isForbidden());
        mvc.perform(post(ruta).session(sesion).with(csrf()).param("habilitado","invalido")).andExpect(status().isBadRequest());
        mvc.perform(post(ruta).session(sesion).with(csrf())).andExpect(status().isBadRequest());
        assertThat(repo.cuenta(estudiante).orElseThrow().habilitado()).isTrue();
    }
    @Test void administradoresProtegidosIncluyendoOtraCuenta() throws Exception {
        jdbc.update("INSERT INTO dbo.Administrador(usuario_id) VALUES(?)",estudianteId);
        var sesion=ingresar(admin);
        mvc.perform(post("/admin/cuentas/"+adminId+"/estado").session(sesion).with(csrf()).param("habilitado","false"))
            .andExpect(status().isForbidden());
        mvc.perform(post("/admin/cuentas/"+estudianteId+"/estado").session(sesion).with(csrf()).param("habilitado","false"))
            .andExpect(status().isNotFound());
        assertThat(repo.cuenta(admin).orElseThrow().habilitado()).isTrue();
        assertThat(repo.cuenta(estudiante).orElseThrow().habilitado()).isTrue();
    }
    @Test void permisosVigentesSeRevalidanAunqueLaSesionConserveRolAnterior() throws Exception {
        var sesion=ingresar(admin);
        jdbc.update("DELETE FROM dbo.Administrador WHERE usuario_id=?",adminId);
        mvc.perform(get("/admin/cuentas").session(sesion)).andExpect(status().isForbidden());
        mvc.perform(post("/admin/cuentas/"+estudianteId+"/estado").session(sesion).with(csrf()).param("habilitado","false"))
            .andExpect(status().isForbidden());
        assertThat(repo.cuenta(estudiante).orElseThrow().habilitado()).isTrue();
    }
    @Test void administradorDeshabilitadoNoUsaSesionAbierta() throws Exception {
        var sesion=ingresar(admin);
        jdbc.update("UPDATE dbo.Usuario SET habilitado=? WHERE usuario_id=?",false,adminId);
        mvc.perform(get("/admin/cuentas").session(sesion)).andExpect(status().isForbidden());
    }
    @Test void paginacionValidaYDatosSeEscapan() throws Exception {
        jdbc.update("UPDATE dbo.Usuario SET nombre=? WHERE usuario_id=?","<script>prueba</script>",estudianteId);
        var sesion=ingresar(admin);
        mvc.perform(get("/admin/cuentas").session(sesion)).andExpect(content().string(containsString("&lt;script&gt;prueba&lt;/script&gt;")))
            .andExpect(content().string(not(containsString("<script>prueba</script>"))));
        for(String pagina:new String[]{"-1","100001","incorrecta"})mvc.perform(get("/admin/cuentas").session(sesion).param("pagina",pagina))
            .andExpect(status().isBadRequest());
        mvc.perform(post("/admin/cuentas/9223372036854775807/estado").session(sesion).with(csrf()).param("habilitado","false"))
            .andExpect(status().isNotFound());
    }
}
