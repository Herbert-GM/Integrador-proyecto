package pe.edu.utp.ensename.service;

import java.net.URI;
import java.net.http.*;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import com.fasterxml.jackson.databind.ObjectMapper;

/** Envío HTTPS: no utiliza SMTP ni registra destinatarios, tokens o respuestas. */
public class CorreoBrevo implements EmisorCorreo {
    private static final org.slf4j.Logger log=org.slf4j.LoggerFactory.getLogger(CorreoBrevo.class);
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
            if(respuesta.statusCode()!=201){
                log.warn("correo_confirmacion proveedor=brevo resultado=rechazado estado_http={}",respuesta.statusCode());
                throw new EmisorCorreo.NoDisponible();
            }
        } catch(InterruptedException e){Thread.currentThread().interrupt();log.warn("correo_confirmacion proveedor=brevo resultado=interrumpido");throw new EmisorCorreo.NoDisponible();}
        catch(java.io.IOException|IllegalArgumentException e){log.warn("correo_confirmacion proveedor=brevo resultado=fallo_conexion_o_configuracion");throw new EmisorCorreo.NoDisponible();}
    }
}
