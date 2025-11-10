import java.rmi.Naming;
import java.rmi.registry.LocateRegistry;

public class Servidor {
    public static void main(String[] args) {
        // Verificar argumentos de línea de comandos
        if (args.length != 2) {
            System.out.println("Uso: java Servidor <ip> <puerto>");
            return;
        }
        // Iniciar el registro RMI y enlazar la implementación del servidor
        try {
            // Obtener IP y puerto desde argumentos
            String ip = args[0];
            int puerto = Integer.parseInt(args[1]);
            // Crear el registro RMI en el puerto especificado
            LocateRegistry.createRegistry(puerto);
            ImplServidor servidor = new ImplServidor();
            Naming.rebind("rmi://" + ip + ":" + puerto + "/ChatServidor", servidor);
            System.out.println("Servidor en " + ip + ":" + puerto);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}