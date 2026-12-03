package pe.edu.utp.ensename.controller;
import org.springframework.web.bind.annotation.*;
import org.springframework.core.env.*;
@ControllerAdvice
public class EstadoInterfaz {
 private final Environment environment;
 public EstadoInterfaz(Environment environment){this.environment=environment;}
 @ModelAttribute("cuentasDisponibles") public boolean cuentas(){return environment.acceptsProfiles(Profiles.of("sqlserver", "postgres"));}
 @ModelAttribute("esDemostracion") public boolean demostracion(){return environment.acceptsProfiles(Profiles.of("demo", "exposicion"));}
 @ModelAttribute("contactosDisponibles") public boolean contactos(){return cuentas()&&!demostracion();}
 @ModelAttribute("sesionIniciada") public boolean sesion(java.security.Principal principal){
  return principal instanceof org.springframework.security.core.Authentication auth
      && auth.isAuthenticated() && !(auth instanceof org.springframework.security.authentication.AnonymousAuthenticationToken);
 }
 @ModelAttribute("paginaActual") public String pagina(jakarta.servlet.http.HttpServletRequest request){return request.getRequestURI();}
 @ModelAttribute("esAdministrador") public boolean administrador(java.security.Principal principal){
  return principal instanceof org.springframework.security.core.Authentication auth && sesion(principal)
      && auth.getAuthorities().stream().anyMatch(a->a.getAuthority().equals("ROLE_ADMINISTRADOR"));
 }
}
