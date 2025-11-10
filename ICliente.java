import java.rmi.Remote;
import java.rmi.RemoteException;

public interface ICliente extends Remote {
    // Métodos remotos del cliente
    void recibirMensaje(String origen, String mensaje) throws RemoteException;
    void notificarConexion(String usuario) throws RemoteException;
    void notificarDesconexion(String usuario) throws RemoteException;
    void recibirSolicitudAmistad(String deUsuario) throws RemoteException;
    void notificarAmistadAceptada(String usuario) throws RemoteException;
}
