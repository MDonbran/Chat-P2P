import java.rmi.Naming;
import java.rmi.registry.LocateRegistry;

public class Servidor {
    public static void main(String[] args) {
        try {
            int puerto = 1099;
            LocateRegistry.createRegistry(puerto);
            ImplServidor servidor = new ImplServidor();
            Naming.rebind("rmi://localhost:" + puerto + "/ChatServidor", servidor);
            System.out.println("Servidor RMI iniciado en puerto " + puerto);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}
