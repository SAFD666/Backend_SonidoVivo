package cl.duoc.sonidovivo.exception;

// HTTP 403: la contraseña es correcta pero un administrador desactivó la cuenta.
public class CuentaDesactivadaException extends RuntimeException {
    public CuentaDesactivadaException(String mensaje) {
        super(mensaje);
    }
}