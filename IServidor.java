import java.rmi.Remote;
import java.rmi.RemoteException;
import java.util.List;

public interface IServidor extends Remote {
    // Registro de un nuevo cliente
    void registrarCliente(ICliente cliente, String nombre) throws RemoteException;

    // Desconexión de un cliente
    void desconectarCliente(String nombre) throws RemoteException;

    // Obtener lista de usuarios conectados
    List<String> obtenerUsuariosConectados() throws RemoteException;
}
