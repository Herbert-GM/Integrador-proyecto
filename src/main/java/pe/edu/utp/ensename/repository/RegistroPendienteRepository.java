package pe.edu.utp.ensename.repository;

import java.time.*;
import java.util.Optional;
import org.springframework.context.annotation.Profile;
import org.springframework.core.env.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository @Profile({"sqlserver","postgres"})
public class RegistroPendienteRepository {
    private final JdbcTemplate jdbc;
    private final boolean postgres;
    public RegistroPendienteRepository(JdbcTemplate jdbc,Environment e){this.jdbc=jdbc;this.postgres=e.acceptsProfiles(Profiles.of("postgres"));}
    public record Pendiente(String correo,String nombre,String hash,String tokenHash,Instant expira,Instant ultimoEnvio,Instant ventana,int envios){}
    private Optional<Pendiente> buscar(String campo,String valor,boolean bloquear){
        String tabla="dbo.RegistroPendiente"+(!postgres&&bloquear?" WITH (UPDLOCK,HOLDLOCK)":"");
        String sql="SELECT correo,nombre,password_hash,token_hash,expira,ultimo_envio,ventana_inicio,envios FROM "+tabla+" WHERE "+campo+"=?"+(postgres&&bloquear?" FOR UPDATE":"");
        return jdbc.query(sql,(r,n)->new Pendiente(r.getString(1),r.getString(2),r.getString(3),r.getString(4),r.getObject(5,OffsetDateTime.class).toInstant(),r.getObject(6,OffsetDateTime.class).toInstant(),r.getObject(7,OffsetDateTime.class).toInstant(),r.getInt(8)),valor).stream().findFirst();
    }
    public Optional<Pendiente> porCorreo(String correo){return buscar("correo",correo,true);}
    public Optional<Pendiente> porToken(String hash,boolean bloquear){return buscar("token_hash",hash,bloquear);}
    public void guardar(Pendiente p,boolean nuevo){
        if(nuevo)jdbc.update("INSERT INTO dbo.RegistroPendiente(correo,nombre,password_hash,token_hash,expira,ultimo_envio,ventana_inicio,envios) VALUES(?,?,?,?,?,?,?,?)",
            p.correo(),p.nombre(),p.hash(),p.tokenHash(),utc(p.expira()),utc(p.ultimoEnvio()),utc(p.ventana()),p.envios());
        else jdbc.update("UPDATE dbo.RegistroPendiente SET token_hash=?,expira=?,ultimo_envio=?,ventana_inicio=?,envios=? WHERE correo=?",
            p.tokenHash(),utc(p.expira()),utc(p.ultimoEnvio()),utc(p.ventana()),p.envios(),p.correo());
    }
    private OffsetDateTime utc(Instant i){return i.atOffset(ZoneOffset.UTC);}
    public void borrar(String correo){jdbc.update("DELETE FROM dbo.RegistroPendiente WHERE correo=?",correo);}
    public void limpiar(Instant limite){jdbc.update("DELETE FROM dbo.RegistroPendiente WHERE expira<?",utc(limite));}
}
