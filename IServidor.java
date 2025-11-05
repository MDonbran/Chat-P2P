import java.rmi.Remote;
import java.rmi.RemoteException;
import java.util.List;

public interface IServidor extends Remote {
    boolean registrarUsuario(String usuario, String contrasena) throws RemoteException;
    boolean login(String usuario, String contrasena, ICliente clienteRef) throws RemoteException;
    void logout(String usuario) throws RemoteException;

    List<String> obtenerAmigosEnLinea(String usuario) throws RemoteException;
    ICliente obtenerReferenciaCliente(String usuario) throws RemoteException;

    boolean enviarSolicitudAmistad(String deUsuario, String aUsuario) throws RemoteException;
    boolean aceptarSolicitudAmistad(String usuario, String amigo) throws RemoteException;

    // devuelve la lista de solicitudes pendiente para ese usuario
    List<String> obtenerSolicitudes(String usuario) throws RemoteException;
}
