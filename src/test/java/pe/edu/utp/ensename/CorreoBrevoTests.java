package pe.edu.utp.ensename;

import java.net.http.*;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.mock.env.MockEnvironment;
import pe.edu.utp.ensename.config.CorreoConfig;
import pe.edu.utp.ensename.service.*;
import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

class CorreoBrevoTests {
    @SuppressWarnings("unchecked")
    @Test void aceptaSolo201YNoSigueRedireccionesNiPublicaRespuestas() throws Exception {
        var cliente=mock(HttpClient.class);HttpResponse<Void> respuesta=mock(HttpResponse.class);
        doReturn(respuesta).when(cliente).send(any(HttpRequest.class),any(HttpResponse.BodyHandler.class));
        var emisor=new CorreoBrevo("clave-ficticia","remitente@example.invalid",new ObjectMapper(),cliente);
        when(respuesta.statusCode()).thenReturn(201);
        emisor.enviarConfirmacion("destino@example.invalid","https://ensename.example/confirmar-correo?token=ficticio");
        var peticion=ArgumentCaptor.forClass(HttpRequest.class);
        verify(cliente).send(peticion.capture(),any(HttpResponse.BodyHandler.class));
        assertThat(peticion.getValue().uri().toString()).isEqualTo("https://api.brevo.com/v3/smtp/email");
        assertThat(peticion.getValue().timeout()).contains(java.time.Duration.ofSeconds(10));
        when(respuesta.statusCode()).thenReturn(302);
        assertThatThrownBy(()->emisor.enviarConfirmacion("destino@example.invalid","https://ensename.example"))
            .isInstanceOf(EmisorCorreo.NoDisponible.class).hasMessageNotContaining("clave-ficticia").hasNoCause();
        verify(cliente,times(2)).send(any(HttpRequest.class),any(HttpResponse.BodyHandler.class));
    }
    @Test void configuracionEvitaHostInyectadoCredencialesEnUrlYServiciosSinPreparar(){
        var e=new MockEnvironment().withProperty("ensename.correo.habilitado","true")
            .withProperty("ensename.correo.api-key","valor-ficticio").withProperty("ensename.correo.remitente","origen@example.invalid");
        for(String url:new String[]{"http://ensename.example","https://usuario:clave@ensename.example","https://ensename.example/ruta","https://ensename.example/?token=valor"})
            assertThatIllegalStateException().isThrownBy(()->CorreoConfig.validar(e.withProperty("ensename.correo.url-publica",url)));
        assertThatCode(()->CorreoConfig.validar(e.withProperty("ensename.correo.url-publica","https://ensename.example"))).doesNotThrowAnyException();
        assertThatIllegalStateException().isThrownBy(()->CorreoConfig.validar(e.withProperty("ensename.correo.api-key","")));
        assertThatCode(()->CorreoConfig.validar(new MockEnvironment())).doesNotThrowAnyException();
    }
}
