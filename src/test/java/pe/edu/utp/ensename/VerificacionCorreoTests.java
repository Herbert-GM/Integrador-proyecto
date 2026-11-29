package pe.edu.utp.ensename;

import java.time.*;
import java.util.UUID;
import java.util.concurrent.atomic.*;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.*;
import org.springframework.context.annotation.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.*;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.*;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import pe.edu.utp.ensename.repository.CuentaRepository;
import pe.edu.utp.ensename.service.*;
import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.response.SecurityMockMvcResultMatchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("sqlserver")
@TestPropertySource(properties={
    "spring.datasource.url=jdbc:h2:mem:verificacion;MODE=MSSQLServer;DB_CLOSE_DELAY=-1",
    "spring.datasource.driver-class-name=org.h2.Driver","spring.datasource.username=sa","spring.datasource.password=",
    "spring.sql.init.mode=always","spring.sql.init.schema-locations=classpath:cuentas.sql,classpath:verificacion.sql",
    "ensename.correo.habilitado=true","ensename.correo.url-publica=https://ensename.example",
    "ensename.correo.api-key=valor-ficticio-para-pruebas","ensename.correo.remitente=remitente@example.invalid"})
class VerificacionCorreoTests {
    @Autowired MockMvc mvc;
    @Autowired CuentaRepository cuentas;
    @Autowired JdbcTemplate jdbc;
    @Autowired PasswordEncoder encoder;
    @Autowired RelojCorreo reloj;
    @MockitoBean EmisorCorreo emisor;
    String correo;
    final AtomicReference<String> enlace=new AtomicReference<>();
    private static final AtomicInteger ips=new AtomicInteger();
    static final String CLAVE="Registro ficticio 2026!";
    static class RelojCorreo extends Clock {
        Instant ahora=Instant.parse("2026-11-28T15:00:00Z");
        public ZoneId getZone(){return ZoneOffset.UTC;}
        public Clock withZone(ZoneId z){return this;}
        public Instant instant(){return ahora;}
    }
    @TestConfiguration static class Configuracion {
        @Bean @Primary RelojCorreo relojCorreo(){return new RelojCorreo();}
    }
    @BeforeEach void preparar(){
        correo=UUID.randomUUID()+"@example.invalid";reloj.ahora=Instant.parse("2026-11-28T15:00:00Z");
        reset(emisor);enlace.set(null);
        doAnswer(a->{enlace.set(a.getArgument(1));return null;}).when(emisor).enviarConfirmacion(anyString(),anyString());
    }
    @AfterEach void limpiarSoloCuentaFicticia(){
        jdbc.update("DELETE FROM dbo.RegistroPendiente WHERE correo=?",correo);
        cuentas.cuenta(correo).ifPresent(c->{
            jdbc.update("DELETE FROM dbo.OrientadorEspecialidad WHERE usuario_id=?",c.id());
            jdbc.update("DELETE FROM dbo.Suscripcion WHERE usuario_id=?",c.id());
            jdbc.update("DELETE FROM dbo.Orientador WHERE usuario_id=?",c.id());
            jdbc.update("DELETE FROM dbo.Usuario WHERE usuario_id=?",c.id());
        });
    }
    RequestPostProcessor origen(){String ip="198.51.100."+(ips.incrementAndGet()%250+1);return r->{r.setRemoteAddr(ip);return r;};}
    void registrar() throws Exception {
        mvc.perform(post("/registro").with(origen()).with(csrf()).param("nombre","Ejemplo de correo").param("correo",correo).param("clave",CLAVE))
            .andExpect(redirectedUrl("/registro/pendiente"));
    }
    String token(){return java.net.URI.create(enlace.get()).getRawQuery().substring("token=".length());}
    @Test void noCreaCuentaNiPermiteIngresoAntesDeConfirmar() throws Exception {
        registrar();assertThat(cuentas.cuenta(correo)).isEmpty();
        String token=token();assertThat(token).hasSize(43);
        String almacenado=jdbc.queryForObject("SELECT token_hash FROM dbo.RegistroPendiente WHERE correo=?",String.class,correo);
        assertThat(almacenado).hasSize(64).isNotEqualTo(token);
        mvc.perform(post("/ingresar").with(origen()).with(csrf()).param("correo",correo).param("clave",CLAVE)).andExpect(unauthenticated());
        mvc.perform(get("/confirmar-correo").param("token",token)).andExpect(status().isOk())
            .andExpect(header().string("Cache-Control","no-store")).andExpect(model().attribute("enlaceValido",true));
        assertThat(cuentas.cuenta(correo)).isEmpty();
        mvc.perform(post("/confirmar-correo").with(origen()).param("token",token)).andExpect(status().isForbidden());
        mvc.perform(post("/confirmar-correo").with(origen()).with(csrf()).param("token",token)).andExpect(redirectedUrl("/ingresar?verificado"));
        assertThat(encoder.matches(CLAVE,cuentas.cuenta(correo).orElseThrow().hash())).isTrue();
        mvc.perform(post("/ingresar").with(origen()).with(csrf()).param("correo",correo).param("clave",CLAVE)).andExpect(authenticated());
        mvc.perform(post("/confirmar-correo").with(origen()).with(csrf()).param("token",token)).andExpect(model().attribute("enlaceValido",false));
        assertThat(jdbc.queryForObject("SELECT count(*) FROM dbo.Usuario WHERE correo=?",Integer.class,correo)).isEqualTo(1);
        assertThat(jdbc.queryForObject("SELECT count(*) FROM dbo.RegistroPendiente WHERE correo=?",Integer.class,correo)).isZero();
    }
    @Test void venceExactamenteALosTreintaMinutosYReenvioInvalidaAnterior() throws Exception {
        registrar();String primero=token();
        reloj.ahora=reloj.ahora.plusSeconds(1800);
        mvc.perform(post("/confirmar-correo").with(origen()).with(csrf()).param("token",primero)).andExpect(model().attribute("enlaceValido",false));
        assertThat(cuentas.cuenta(correo)).isEmpty();
        mvc.perform(post("/registro/reenviar").with(origen()).with(csrf()).param("correo",correo)).andExpect(redirectedUrl("/registro/pendiente?reenviado"));
        String nuevo=token();assertThat(nuevo).isNotEqualTo(primero);
        mvc.perform(get("/confirmar-correo").param("token",primero)).andExpect(model().attribute("enlaceValido",false));
        mvc.perform(post("/confirmar-correo").with(origen()).with(csrf()).param("token",nuevo)).andExpect(redirectedUrl("/ingresar?verificado"));
    }
    @Test void reenvioTieneEsperaYMaximoPorDireccionAunqueCambieLaIp() throws Exception {
        registrar();String primero=token();
        mvc.perform(post("/registro/reenviar").with(origen()).with(csrf()).param("correo",correo));
        verify(emisor,times(1)).enviarConfirmacion(eq(correo),anyString());
        assertThat(token()).isEqualTo(primero);
        for(int i=0;i<7;i++){
            reloj.ahora=reloj.ahora.plusSeconds(61);
            mvc.perform(post("/registro/reenviar").with(origen()).with(csrf()).param("correo",correo));
        }
        verify(emisor,times(5)).enviarConfirmacion(eq(correo),anyString());
        reloj.ahora=reloj.ahora.plusSeconds(3600);
        mvc.perform(post("/registro/reenviar").with(origen()).with(csrf()).param("correo",correo));
        verify(emisor,times(6)).enviarConfirmacion(eq(correo),anyString());
    }
    @Test void registroRepetidoNoCambiaLaContrasenaPendiente() throws Exception {
        registrar();reloj.ahora=reloj.ahora.plusSeconds(61);
        mvc.perform(post("/registro").with(origen()).with(csrf()).param("nombre","Otro nombre").param("correo",correo).param("clave","Contrasena distinta 2026!"))
            .andExpect(redirectedUrl("/registro/pendiente"));
        mvc.perform(post("/confirmar-correo").with(origen()).with(csrf()).param("token",token())).andExpect(status().is3xxRedirection());
        assertThat(encoder.matches(CLAVE,cuentas.cuenta(correo).orElseThrow().hash())).isTrue();
        assertThat(cuentas.cuenta(correo).orElseThrow().nombre()).isEqualTo("Ejemplo de correo");
    }
    @Test void falloDeEnvioReviertePendienteSinHabilitarCuenta() throws Exception {
        doThrow(new EmisorCorreo.NoDisponible()).when(emisor).enviarConfirmacion(anyString(),anyString());
        mvc.perform(post("/registro").with(origen()).with(csrf()).param("nombre","Ejemplo").param("correo",correo).param("clave",CLAVE))
            .andExpect(view().name("registro")).andExpect(model().hasErrors())
            .andExpect(content().string(org.hamcrest.Matchers.containsString("No se pudo enviar el correo")))
            .andExpect(content().string(org.hamcrest.Matchers.not(org.hamcrest.Matchers.containsString("La contraseña debe tener entre 12 y 64"))));
        assertThat(cuentas.cuenta(correo)).isEmpty();
        assertThat(jdbc.queryForObject("SELECT count(*) FROM dbo.RegistroPendiente WHERE correo=?",Integer.class,correo)).isZero();
    }
    @Test void noEnumeraCuentasYConservaLasExistentes() throws Exception {
        cuentas.registrar("Cuenta anterior",correo,encoder.encode(CLAVE));
        registrar();verifyNoInteractions(emisor);
        mvc.perform(post("/registro/reenviar").with(origen()).with(csrf()).param("correo",correo)).andExpect(redirectedUrl("/registro/pendiente?reenviado"));
        mvc.perform(post("/registro/reenviar").with(origen()).with(csrf()).param("correo","nadie@example.invalid")).andExpect(redirectedUrl("/registro/pendiente?reenviado"));
        mvc.perform(post("/ingresar").with(origen()).with(csrf()).param("correo",correo).param("clave",CLAVE)).andExpect(authenticated());
    }
    @Test void tokensInvalidosYCorreosMalFormadosNoProducenEnvios() throws Exception {
        mvc.perform(get("/confirmar-correo").param("token","<script>"))
            .andExpect(model().attribute("enlaceValido",false));
        mvc.perform(post("/registro/reenviar").with(origen()).with(csrf()).param("correo","no-es-correo"))
            .andExpect(view().name("correo-pendiente")).andExpect(model().hasErrors());
        verifyNoInteractions(emisor);
    }
}
