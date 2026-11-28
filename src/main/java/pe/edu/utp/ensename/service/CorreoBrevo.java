package pe.edu.utp.ensename.service;

import java.net.URI;
import java.net.http.*;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import com.fasterxml.jackson.databind.ObjectMapper;

/** Envío HTTPS: no utiliza SMTP ni registra destinatarios, tokens o respuestas. */
public class CorreoBrevo implements EmisorCorreo {
    private final String clave;
    private final String remitente;
    private final ObjectMapper json;
    private final HttpClient cliente;
    public CorreoBrevo(String clave,String remitente,ObjectMapper json){
        this(clave,remitente,json,HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5))
            .followRedirects(HttpClient.Redirect.NEVER).build());
    }
    public CorreoBrevo(String clave,String remitente,ObjectMapper json,HttpClient cliente){
        this.clave=clave;this.remitente=remitente;this.json=json;this.cliente=cliente;
    }
    @Override public void enviarConfirmacion(String destinatario,String enlace){
        try {
            String cuerpo=json.writeValueAsString(Map.of("sender",Map.of("name","ENSEÑA-ME","email",remitente),
                "to",List.of(Map.of("email",destinatario)),"subject","Confirma tu correo en ENSEÑA-ME",
                "textContent","Confirma el correo de tu registro en ENSEÑA-ME abriendo este enlace:\n\n"+enlace
                    +"\n\nEl enlace vence en 30 minutos y se utiliza una sola vez. Si no solicitaste el registro, ignora este mensaje. No compartas el enlace ni tu contraseña."));
            var peticion=HttpRequest.newBuilder(URI.create("https://api.brevo.com/v3/smtp/email"))
                .timeout(Duration.ofSeconds(10)).header("api-key",clave).header("Content-Type","application/json")
                .POST(HttpRequest.BodyPublishers.ofString(cuerpo,java.nio.charset.StandardCharsets.UTF_8)).build();
            var respuesta=cliente.send(peticion,HttpResponse.BodyHandlers.discarding());
            if(respuesta.statusCode()!=201)throw new EmisorCorreo.NoDisponible();
        } catch(InterruptedException e){Thread.currentThread().interrupt();throw new EmisorCorreo.NoDisponible();}
        catch(java.io.IOException|IllegalArgumentException e){throw new EmisorCorreo.NoDisponible();}
    }
}
