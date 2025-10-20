
import java.rmi.Naming;
import java.util.Scanner;

public class Cliente {
    public static void main(String[] args) {
        try {
            Scanner sc = new Scanner(System.in);
            System.out.print("Tu nombre de usuario: ");
            String nombre = sc.nextLine();

            IServidor servidor = (IServidor) Naming.lookup("rmi://localhost:1099/ChatServidor");
            ImplCliente cliente = new ImplCliente(nombre);
            servidor.registrarCliente(cliente, nombre);

            // Mostrar lista de usuarios
            System.out.println("Usuarios conectados: " + servidor.obtenerUsuariosConectados());

            // Bucle de envío directo
            while (true) {
                System.out.print("\nEnviar a (usuario o 'salir'): ");
                String destino = sc.nextLine();
                if (destino.equalsIgnoreCase("salir")) {
                    servidor.desconectarCliente(nombre);
                    System.exit(0);
                }

                System.out.print("Mensaje: ");
                String mensaje = sc.nextLine();

                // Buscar al cliente destino
                ICliente receptor = null;
                try {
                    receptor = (ICliente) Naming.lookup("rmi://localhost:1099/" + destino);
                    receptor.recibirMensaje(nombre, mensaje);
                } catch (Exception e) {
                    System.out.println("No se pudo enviar mensaje a " + destino);
                }
            }

        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}
