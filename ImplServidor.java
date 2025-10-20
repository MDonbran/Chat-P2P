
import java.rmi.RemoteException;
import java.rmi.server.UnicastRemoteObject;
import java.util.*;

public class ImplServidor extends UnicastRemoteObject implements IServidor {
    private final Map<String, ICliente> clientes = new HashMap<>();

    public ImplServidor() throws RemoteException {
        super();
    }

    @Override
    public synchronized void registrarCliente(ICliente cliente, String nombre) throws RemoteException {
        clientes.put(nombre, cliente);
        System.out.println("Cliente conectado: " + nombre);

        // Avisar a todos los demás
        notificarATodos("🟢 " + nombre + " se ha conectado.", nombre);

        // Enviar al nuevo cliente la lista actual
        for (String u : clientes.keySet()) {
            if (!u.equals(nombre))
                cliente.notificar("Usuario en línea: " + u);
        }
    }

    @Override
    public synchronized void desconectarCliente(String nombre) throws RemoteException {
        clientes.remove(nombre);
        notificarATodos("🔴 " + nombre + " se ha desconectado.", nombre);
    }

    private void notificarATodos(String msg, String except) throws RemoteException {
        for (Map.Entry<String, ICliente> e : clientes.entrySet()) {
            if (!e.getKey().equals(except)) {
                try {
                    e.getValue().notificar(msg);
                } catch (Exception ex) {
                    System.out.println("Error notificando a " + e.getKey());
                }
            }
        }
    }

    @Override
    public List<String> obtenerUsuariosConectados() throws RemoteException {
        return new ArrayList<>(clientes.keySet());
    }
}
