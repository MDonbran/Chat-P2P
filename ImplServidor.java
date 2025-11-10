import java.rmi.server.UnicastRemoteObject;
import java.rmi.RemoteException;
import java.util.*;
import java.io.*;

public class ImplServidor extends UnicastRemoteObject implements IServidor {
    private final String FICHERO = "usuarios.txt";
    private final Map<String,String> usuarios = new HashMap<>();
    private final Map<String,Set<String>> amigos = new HashMap<>();
    private final Map<String,Set<String>> solicitudes = new HashMap<>();
    private final Map<String,ICliente> enLinea = new HashMap<>();

    public ImplServidor() throws RemoteException {
        super();
        cargar();
    }

    private synchronized void cargar() {
        // Cargar datos de usuarios desde el fichero
        usuarios.clear();
        amigos.clear();
        solicitudes.clear();
        File f = new File(FICHERO);
        if (!f.exists()) return;
        // Leer el fichero línea por línea
        try (BufferedReader br = new BufferedReader(new FileReader(f))) {
            String linea;
            while ((linea = br.readLine()) != null) {
                // Procesar cada línea del fichero
                if (linea.trim().isEmpty()) continue;
                // Formato: usuario;contrasena;amigo1,amigo2,...;solicitud1,solicitud2,...
                String[] p = linea.split(";", -1);
                String user = p.length>0? p[0].trim() : "";
                String pass = p.length>1? p[1].trim() : "";
                String amigosStr = p.length>2? p[2].trim() : "";
                String solsStr = p.length>3? p[3].trim() : "";
                // Almacenar datos en las estructuras correspondientes
                usuarios.put(user, pass);
                // Procesar amigos
                Set<String> sa = new HashSet<>();
                if (!amigosStr.isEmpty()) {
                    for (String a : amigosStr.split(",")) if (!a.trim().isEmpty()) sa.add(a.trim());
                }
                amigos.put(user, sa);
                // Procesar solicitudes
                Set<String> ss = new HashSet<>();
                if (!solsStr.isEmpty()) {
                    for (String s : solsStr.split(",")) if (!s.trim().isEmpty()) ss.add(s.trim());
                }
                solicitudes.put(user, ss);
            }
        } catch (IOException e) {
            System.err.println("Error lectura: " + e.getMessage());
        }
    }

    private synchronized void guardar() {
        // Guardar datos de usuarios en el fichero
        try (PrintWriter pw = new PrintWriter(new FileWriter(FICHERO))) {
            // Escribir cada usuario en una línea
            for (String u : usuarios.keySet()) {
                // Formato: usuario;contrasena;amigo1,amigo2,...;solicitud1,solicitud2,...
                String pass = usuarios.get(u);
                String amigosStr = String.join(",", amigos.getOrDefault(u, Collections.emptySet()));
                String solsStr = String.join(",", solicitudes.getOrDefault(u, Collections.emptySet()));
                pw.println(u + ";" + pass + ";" + amigosStr + ";" + solsStr);
            }
        } catch (IOException e) {
            System.err.println("Error escritura: " + e.getMessage());
        }
    }

    @Override
    public synchronized boolean registrarUsuario(String usuario, String contrasena) throws RemoteException {
        // Registrar un nuevo usuario
        // Validar entradas
        if (usuario==null || contrasena==null) return false;
        if (usuario.isBlank()) return false;
        if (usuarios.containsKey(usuario)) return false;
        // Añadir nuevo usuario
        usuarios.put(usuario, contrasena);
        amigos.putIfAbsent(usuario, new HashSet<>());
        solicitudes.putIfAbsent(usuario, new HashSet<>());
        // Guardar cambios en el fichero
        guardar();
        return true;
    }

    @Override
    public synchronized boolean cambiarContrasena(String usuario, String viejaContrasena, String nuevaContrasena) throws RemoteException {
        // Cambiar la contraseña de un usuario
        // Validar entradas
        if (!usuarios.containsKey(usuario)) return false;
        if (!usuarios.get(usuario).equals(viejaContrasena)) return false;
        if (nuevaContrasena == null || nuevaContrasena.trim().isEmpty()) return false;
        // Actualizar contraseña
        usuarios.put(usuario, nuevaContrasena);
        // Guardar cambios en el fichero
        guardar();
        return true;
    }

    @Override
    public synchronized boolean login(String usuario, String contrasena, ICliente clienteRef) throws RemoteException {
        // Iniciar sesión de un usuario
        // Validar entradas
        if (!usuarios.containsKey(usuario)) return false;
        if (!usuarios.get(usuario).equals(contrasena)) return false;
        enLinea.put(usuario, clienteRef);
        // Notificar a los amigos sobre la conexión
        Set<String> misAmigos = amigos.getOrDefault(usuario, Collections.emptySet());
        for (String amigo : misAmigos) {
            ICliente stubAmigo = enLinea.get(amigo);
            if (stubAmigo != null) {
                try { 
                    stubAmigo.notificarConexion(usuario);
                } catch (Exception ex) {}
            }
        }
        // Notificar al usuario sobre amigos en línea y solicitudes pendientes
        if (clienteRef != null) {
            for (String amigo : misAmigos) {
                if (enLinea.containsKey(amigo)) {
                    try {
                        clienteRef.notificarConexion(amigo);
                    } catch (Exception ex) {}
                }
            }
        }
        // Enviar solicitudes pendientes
        Set<String> pend = solicitudes.getOrDefault(usuario, Collections.emptySet());
        if (pend!=null && !pend.isEmpty() && clienteRef!=null) {
            for (String s : new HashSet<>(pend)) {
                try { clienteRef.recibirSolicitudAmistad(s); } catch (Exception ex) {}
            }
        }
        return true;
    }

    @Override
    public synchronized void logout(String usuario) throws RemoteException {
        // Cerrar sesión de un usuario
        enLinea.remove(usuario);
        // Notificar a los amigos sobre la desconexión
        for (String a : amigos.getOrDefault(usuario, Collections.emptySet())) {
            ICliente stubA = enLinea.get(a);
            if (stubA != null) {
                try { stubA.notificarDesconexion(usuario); } catch (Exception ex) {}
            }
        }
    }

    @Override
    public synchronized List<String> obtenerAmigosEnLinea(String usuario) throws RemoteException {
        // Obtener lista de amigos en línea
        List<String> res = new ArrayList<>();
        for (String a : amigos.getOrDefault(usuario, Collections.emptySet())) {
            if (enLinea.containsKey(a)) res.add(a);
        }
        return res;
    }

    @Override
    public synchronized List<String> obtenerTodosAmigos(String usuario) throws RemoteException {
        // Obtener todos los amigos de un usuario
        return new ArrayList<>(amigos.getOrDefault(usuario, Collections.emptySet()));
    }

    @Override
    public synchronized ICliente obtenerReferenciaCliente(String usuario) throws RemoteException {
        // Obtener la referencia remota del cliente
        return enLinea.get(usuario);
    }

    @Override
    public synchronized boolean enviarSolicitudAmistad(String deUsuario, String aUsuario) throws RemoteException {
        // Enviar solicitud de amistad
        // Validar entradas
        if (!usuarios.containsKey(aUsuario)) return false;
        if (amigos.getOrDefault(deUsuario, Collections.emptySet()).contains(aUsuario)) return false;
        // Añadir solicitud pendiente
        solicitudes.computeIfAbsent(aUsuario, k->new HashSet<>()).add(deUsuario);
        ICliente receptor = enLinea.get(aUsuario);
        // Notificar al receptor si está en línea
        if (receptor != null) {
            try { receptor.recibirSolicitudAmistad(deUsuario); } catch (Exception ex) {}
        }
        // Guardar cambios en el fichero
        guardar();
        return true;
    }

    @Override
    public synchronized boolean aceptarSolicitudAmistad(String usuario, String amigo) throws RemoteException {
        // Aceptar solicitud de amistad
        // Validar entradas
        Set<String> pend = solicitudes.getOrDefault(usuario, new HashSet<>());
        if (!pend.contains(amigo)) return false;
        pend.remove(amigo);
        amigos.computeIfAbsent(usuario, k->new HashSet<>()).add(amigo);
        amigos.computeIfAbsent(amigo, k->new HashSet<>()).add(usuario);
        ICliente stubAmigo = enLinea.get(amigo);
        ICliente stubUsuario = enLinea.get(usuario);
        // Notificar al amigo sobre la nueva amistad
        if (stubAmigo!=null) {
            try { stubAmigo.notificarAmistadAceptada(usuario); } catch (Exception ex) {}
        }
        // Notificar al usuario que aceptó la solicitud
        if (stubUsuario!=null) {
            try { stubUsuario.notificarAmistadAceptada(amigo); } catch (Exception ex) {}
        }
        // Guardar cambios en el fichero
        guardar();
        return true;
    }

    @Override
    public synchronized List<String> obtenerSolicitudes(String usuario) throws RemoteException {
        // Obtener solicitudes de amistad pendientes
        Set<String> pend = solicitudes.getOrDefault(usuario, new HashSet<>());
        return new ArrayList<>(pend);
    }
}