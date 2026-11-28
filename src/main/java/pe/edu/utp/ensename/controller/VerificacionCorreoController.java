package pe.edu.utp.ensename.controller;

import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import org.springframework.context.annotation.Profile;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import pe.edu.utp.ensename.service.*;

@Controller @Profile({"sqlserver","postgres"})
public class VerificacionCorreoController {
    private final VerificacionCorreoService servicio;
    public VerificacionCorreoController(VerificacionCorreoService servicio){this.servicio=servicio;}
    public static class Reenvio {
        @NotBlank @Email @Size(max=254) private String correo;
        public String getCorreo(){return correo;} public void setCorreo(String correo){this.correo=correo;}
    }
    private void habilitada(HttpServletResponse respuesta){
        respuesta.setHeader("Cache-Control","no-store");
        if(!servicio.habilitada())throw new ResponseStatusException(HttpStatus.NOT_FOUND);
    }
    @GetMapping("/registro/pendiente") String pendiente(Model model,HttpServletResponse respuesta){
        habilitada(respuesta);model.addAttribute("reenvio",new Reenvio());return "correo-pendiente";
    }
    @PostMapping("/registro/reenviar") String reenviar(@Valid @ModelAttribute("reenvio") Reenvio formulario,
            BindingResult errores,Model model,HttpServletResponse respuesta){
        habilitada(respuesta);
        if(errores.hasErrors())return "correo-pendiente";
        try{servicio.reenviar(formulario.getCorreo());}
        catch(EmisorCorreo.NoDisponible e){model.addAttribute("correoNoDisponible",true);return "correo-pendiente";}
        catch(org.springframework.dao.DuplicateKeyException e){/* Respuesta indistinguible ante solicitudes simultáneas. */}
        return "redirect:/registro/pendiente?reenviado";
    }
    // Visitar el enlace no consume el token: los escáneres de correo pueden abrirlo antes que el usuario.
    @GetMapping("/confirmar-correo") String mostrar(@RequestParam(defaultValue="") String token,Model model,HttpServletResponse respuesta){
        habilitada(respuesta);boolean valido=servicio.valido(token);
        model.addAttribute("enlaceValido",valido);if(valido)model.addAttribute("tokenConfirmacion",token);return "confirmar-correo";
    }
    @PostMapping("/confirmar-correo") String confirmar(@RequestParam(defaultValue="") String token,Model model,HttpServletResponse respuesta){
        habilitada(respuesta);
        if(servicio.confirmar(token))return "redirect:/ingresar?verificado";
        model.addAttribute("enlaceValido",false);return "confirmar-correo";
    }
}
