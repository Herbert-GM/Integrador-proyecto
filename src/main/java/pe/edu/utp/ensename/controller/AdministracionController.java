package pe.edu.utp.ensename.controller;

import java.security.Principal;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import pe.edu.utp.ensename.service.AdministracionService;

@Controller
@Profile({"sqlserver", "postgres"})
@RequestMapping("/admin")
public class AdministracionController {
    private final AdministracionService administracion;
    public AdministracionController(AdministracionService administracion){this.administracion=administracion;}
    @GetMapping String inicio(){return "redirect:/admin/cuentas";}
    @GetMapping("/cuentas") String cuentas(Principal principal,@RequestParam(defaultValue="0") int pagina,Model model){
        model.addAttribute("resultado",administracion.listar(principal.getName(),pagina));
        return "admin/cuentas";
    }
    @PostMapping("/cuentas/{id}/estado") String cambiar(Principal principal,@PathVariable long id,@RequestParam boolean habilitado){
        administracion.cambiarEstado(principal.getName(),id,habilitado);
        return "redirect:/admin/cuentas?actualizado";
    }
}
