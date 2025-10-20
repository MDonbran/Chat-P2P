import java.rmi.RemoteException;
import java.rmi.server.UnicastRemoteObject;

public class ImplCliente extends UnicastRemoteObject implements ICliente {
    private final String nombre;

    public ImplCliente(String nombre) throws RemoteException {
        super();
        this.nombre = nombre;
    }

    @Override
    public void notificar(String mensaje) throws RemoteException {
        System.out.println(mensaje);
    }

    @Override
    public void recibirMensaje(String emisor, String mensaje) throws RemoteException {
        System.out.println("💬 " + emisor + ": " + mensaje);
    }

    @Override
    public String getNombre() throws RemoteException {
        return nombre;
    }
}
