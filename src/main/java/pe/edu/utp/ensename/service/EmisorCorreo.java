package pe.edu.utp.ensename.service;

public interface EmisorCorreo {
    void enviarConfirmacion(String destinatario, String enlace);
    class NoDisponible extends RuntimeException {
        public NoDisponible(){super("El servicio de correo no está disponible. Inténtalo de nuevo más tarde.");}
    }
}
