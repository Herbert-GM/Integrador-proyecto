package pe.edu.utp.ensename.config;

import java.net.URI;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.*;
import org.springframework.core.env.Environment;
import org.springframework.jdbc.core.JdbcTemplate;
import com.fasterxml.jackson.databind.ObjectMapper;
import pe.edu.utp.ensename.service.*;

@Configuration
@Profile({"sqlserver","postgres"})
public class CorreoConfig {
    public static void validar(Environment e){
        if(!e.getProperty("ensename.correo.habilitado",Boolean.class,false))return;
        try {
            URI base=URI.create(e.getProperty("ensename.correo.url-publica",""));
            if(!"https".equals(base.getScheme())||base.getHost()==null||base.getUserInfo()!=null
                    ||base.getRawQuery()!=null||base.getFragment()!=null
                    ||!(base.getPath().isEmpty()||base.getPath().equals("/")))throw new IllegalArgumentException();
            if(e.getProperty("ensename.correo.api-key","").isBlank()
                ||!e.getProperty("ensename.correo.remitente","").matches("[^\\s@]+@[^\\s@]+\\.[^\\s@]+"))throw new IllegalArgumentException();
        }catch(IllegalArgumentException ex){throw new IllegalStateException("Configura URL pública HTTPS sin ruta y el remitente verificado/API key de Brevo antes de activar el correo.");}
    }
    @Bean EmisorCorreo emisorCorreo(Environment e,ObjectMapper json){
        return new CorreoBrevo(e.getProperty("ensename.correo.api-key",""),e.getProperty("ensename.correo.remitente",""),json);
    }
    @Bean @ConditionalOnProperty(name="ensename.correo.habilitado",havingValue="true")
    ApplicationRunner comprobarCorreo(Environment e,JdbcTemplate jdbc){return args->{
        validar(e);jdbc.queryForList("SELECT correo FROM dbo.RegistroPendiente WHERE 1=0");
    };}
}
