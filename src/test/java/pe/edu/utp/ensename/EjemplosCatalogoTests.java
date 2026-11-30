package pe.edu.utp.ensename;

import java.time.Clock;
import org.junit.jupiter.api.Test;
import org.springframework.mock.env.MockEnvironment;
import pe.edu.utp.ensename.model.*;
import pe.edu.utp.ensename.repository.DemoOrientadorRepository;
import pe.edu.utp.ensename.service.*;
import pe.edu.utp.ensename.controller.ContactoController;
import static org.assertj.core.api.Assertions.*;

class EjemplosCatalogoTests {
    @Test void especialidadesTienenEjemplosBuscablesSinTelefonosNiCuentas() {
        var clock=Clock.systemUTC();
        var servicio=new CatalogoService(new DemoOrientadorRepository(clock),clock,true);
        assertThat(EjemplosCatalogo.crear()).hasSize(12).allMatch(p->p.isEjemplo()&&p.whatsapp()==null&&p.suscripcion()==null);
        for(var tema:Especialidad.values()) assertThat(servicio.buscar(tema)).anyMatch(Orientador::isEjemplo);
        assertThat(servicio.buscar(Especialidad.INGLES,"conversacion")).extracting(Orientador::id).containsExactly(-102L);
        assertThat(servicio.buscar(Especialidad.ADMINISTRACION,"emprendimiento")).extracting(Orientador::id).containsExactly(-104L);
        assertThat(servicio.detalleVisible(-101)).isPresent();
        assertThat(new CatalogoService(new DemoOrientadorRepository(clock),clock,false).detalleVisible(-101)).isEmpty();
    }
}
