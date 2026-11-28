package pe.edu.utp.ensename.service;

import java.time.*;
import java.security.*;
import java.util.*;
import org.springframework.context.annotation.Profile;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pe.edu.utp.ensename.repository.*;

@Service @Profile({"sqlserver","postgres"})
public class VerificacionCorreoService {
    private final RegistroPendienteRepository pendientes;
    private final CuentaRepository cuentas;
    private final EmisorCorreo emisor;
    private final Clock clock;
    private final Environment env;
    private final SecureRandom random=new SecureRandom();
    public VerificacionCorreoService(RegistroPendienteRepository p,CuentaRepository c,EmisorCorreo e,Clock clock,Environment env){this.pendientes=p;this.cuentas=c;this.emisor=e;this.clock=clock;this.env=env;}
    public boolean habilitada(){return env.getProperty("ensename.correo.habilitado",Boolean.class,false);}
    @Transactional public void solicitar(String nombre,String correo,String hash){enviar(nombre,correo,hash);}
    @Transactional public void reenviar(String correo){enviar(null,correo,null);}
    private void enviar(String nombre,String correo,String hash){
        if(!habilitada())return;
        correo=correo.strip().toLowerCase(Locale.ROOT);
        if(cuentas.cuenta(correo).isPresent())return;
        Instant ahora=clock.instant();
        pendientes.limpiar(ahora.minus(Duration.ofDays(1)));
        var existente=pendientes.porCorreo(correo);
        if(existente.isEmpty()&&hash==null)return;
        int envios=1;Instant ventana=ahora;
        if(existente.isPresent()){
            var p=existente.get();
            if(ahora.isBefore(p.ultimoEnvio().plusSeconds(60)))return;
            if(ahora.isBefore(p.ventana().plus(Duration.ofHours(1)))){
                if(p.envios()>=5)return;envios=p.envios()+1;ventana=p.ventana();
            }
            // Un reenvío o registro repetido no cambia la contraseña ni el nombre originales.
            nombre=p.nombre();hash=p.hash();
        }
        byte[] bytes=new byte[32];random.nextBytes(bytes);
        String token=Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        var nuevo=new RegistroPendienteRepository.Pendiente(correo,nombre,hash,resumen(token),ahora.plus(Duration.ofMinutes(30)),ahora,ventana,envios);
        pendientes.guardar(nuevo,existente.isEmpty());
        String base=env.getProperty("ensename.correo.url-publica","").replaceFirst("/+$","");
        // La URL procede de configuración validada, nunca de Host/Forwarded del visitante.
        emisor.enviarConfirmacion(correo,base+"/confirmar-correo?token="+token);
    }
    public boolean valido(String token){return habilitada()&&formato(token)&&pendientes.porToken(resumen(token),false).filter(p->clock.instant().isBefore(p.expira())).isPresent();}
    @Transactional public boolean confirmar(String token){
        if(!habilitada()||!formato(token))return false;
        var pendiente=pendientes.porToken(resumen(token),true);
        if(pendiente.isEmpty()||!clock.instant().isBefore(pendiente.get().expira()))return false;
        var p=pendiente.get();
        if(cuentas.cuenta(p.correo()).isEmpty())cuentas.registrar(p.nombre(),p.correo(),p.hash());
        pendientes.borrar(p.correo());
        return true;
    }
    private boolean formato(String token){return token!=null&&token.matches("[A-Za-z0-9_-]{43}");}
    public static String resumen(String token){try{return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(token.getBytes(java.nio.charset.StandardCharsets.UTF_8)));}catch(NoSuchAlgorithmException e){throw new IllegalStateException("SHA-256 no disponible");}}
}
