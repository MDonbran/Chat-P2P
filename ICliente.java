import java.rmi.Remote;
import java.rmi.RemoteException;

public interface ICliente extends Remote {
    // Recibir notificación del servidor (nuevo cliente, desconexión, etc.)
    void notificar(String mensaje) throws RemoteException;

    // Recibir mensaje directo de otro cliente
    void recibirMensaje(String emisor, String mensaje) throws RemoteException;

    // Obtener nombre de usuario
    String getNombre() throws RemoteException;
}
