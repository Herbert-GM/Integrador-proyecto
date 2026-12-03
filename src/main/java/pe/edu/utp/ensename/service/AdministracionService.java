package pe.edu.utp.ensename.service;

import java.util.List;
import org.springframework.context.annotation.Profile;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
import pe.edu.utp.ensename.repository.CuentaRepository;

@Service
@Profile({"sqlserver", "postgres"})
public class AdministracionService {
    private final CuentaRepository repo;
    private static final int LIMITE=20;
    public AdministracionService(CuentaRepository repo){this.repo=repo;}
    private CuentaRepository.Cuenta autorizar(String correo){
        return repo.cuenta(correo).filter(c->c.habilitado()&&c.administrador())
            .orElseThrow(()->new ResponseStatusException(HttpStatus.FORBIDDEN));
    }
    public record Pagina(List<CuentaRepository.ResumenCuenta> cuentas,int numero,long total,boolean siguiente){}
    public Pagina listar(String correo,int pagina){
        autorizar(correo);
        if(pagina<0||pagina>100000)throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
        long total=repo.totalCuentas();
        return new Pagina(repo.listarCuentas(pagina,LIMITE),pagina,total,((long)pagina+1)*LIMITE<total);
    }
    public void cambiarEstado(String correo,long id,boolean habilitado){
        var actor=autorizar(correo);
        if(actor.id()==id)throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        if(!repo.cambiarHabilitado(id,habilitado))throw new ResponseStatusException(HttpStatus.NOT_FOUND);
    }
}
