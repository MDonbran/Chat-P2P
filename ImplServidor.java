import java.rmi.server.UnicastRemoteObject;
import java.rmi.RemoteException;
import java.util.*;
import java.io.*;
import java.nio.file.*;

public class ImplServidor extends UnicastRemoteObject implements IServidor {
    private static final long serialVersionUID = 1L;
    private final String FICHERO = "usuarios.txt";
    private final String BACKUP_DIR = "backups";

    // Estructuras en memoria
    private final Map<String, String> usuarios = new HashMap<>();          // usuario -> contraseña
    private final Map<String, Set<String>> amigos = new HashMap<>();       // usuario -> conjunto de amigos
    private final Map<String, Set<String>> solicitudes = new HashMap<>();  // usuario -> solicitudes pendientes
    private final Map<String, ICliente> enLinea = new HashMap<>();         // usuario -> referencia RMI

    public ImplServidor() throws RemoteException {
        super();
        crearBackupDir();
        cargarDatos();
        System.out.println("Servidor iniciado. Usuarios cargados: " + usuarios.size());
    }

    private void crearBackupDir() {
        try {
            Files.createDirectories(Paths.get(BACKUP_DIR));
        } catch (IOException e) {
            System.err.println("No se pudo crear directorio de backups: " + e.getMessage());
        }
    }

    private synchronized void cargarDatos() {
        usuarios.clear();
        amigos.clear();
        solicitudes.clear();
        
        Path archivo = Paths.get(FICHERO);
        if (!Files.exists(archivo)) {
            System.out.println("Archivo de usuarios no encontrado. Se creará uno nuevo.");
            return;
        }

        try (BufferedReader br = Files.newBufferedReader(archivo)) {
            String linea;
            int contador = 0;
            while ((linea = br.readLine()) != null) {
                if (linea.trim().isEmpty()) continue;
                
                String[] partes = linea.split(";", -1);
                if (partes.length < 4) {
                    System.err.println("Línea inválida: " + linea);
                    continue;
                }

                String usuario = partes[0].trim();
                String contraseña = partes[1].trim();
                String amigosStr = partes[2].trim();
                String solicitudesStr = partes[3].trim();

                usuarios.put(usuario, contraseña);

                // Cargar amigos
                Set<String> setAmigos = new HashSet<>();
                if (!amigosStr.isEmpty()) {
                    Collections.addAll(setAmigos, amigosStr.split(","));
                }
                amigos.put(usuario, setAmigos);

                // Cargar solicitudes pendientes
                Set<String> setSolicitudes = new HashSet<>();
                if (!solicitudesStr.isEmpty()) {
                    Collections.addAll(setSolicitudes, solicitudesStr.split(","));
                }
                solicitudes.put(usuario, setSolicitudes);

                contador++;
            }
            System.out.println("Usuarios cargados: " + contador);
        } catch (IOException e) {
            System.err.println("Error cargando datos: " + e.getMessage());
        }
    }

    private synchronized void guardarDatos() {
        crearBackup(); // Crear backup antes de guardar

        try (PrintWriter pw = new PrintWriter(new FileWriter(FICHERO))) {
            for (String usuario : usuarios.keySet()) {
                String contraseña = usuarios.get(usuario);
                String amigosStr = String.join(",", amigos.getOrDefault(usuario, Collections.emptySet()));
                String solicitudesStr = String.join(",", solicitudes.getOrDefault(usuario, Collections.emptySet()));
                pw.println(usuario + ";" + contraseña + ";" + amigosStr + ";" + solicitudesStr);
            }
            System.out.println("Datos guardados correctamente.");
        } catch (IOException e) {
            System.err.println("Error guardando datos: " + e.getMessage());
        }
    }

    private void crearBackup() {
        try {
            String timestamp = String.valueOf(System.currentTimeMillis());
            Path backupFile = Paths.get(BACKUP_DIR, "usuarios_backup_" + timestamp + ".txt");
            Files.copy(Paths.get(FICHERO), backupFile, StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException e) {
            System.err.println("Error creando backup: " + e.getMessage());
        }
    }

    @Override
    public synchronized boolean registrarUsuario(String usuario, String contraseña) throws RemoteException {
        if (usuario == null || contraseña == null || usuario.trim().isEmpty() || contraseña.trim().isEmpty()) {
            System.out.println("[Registro Fallido] Campos vacíos para usuario: " + usuario);
            return false;
        }

        if (usuarios.containsKey(usuario)) {
            System.out.println("[Registro Fallido] Usuario ya existe: " + usuario);
            return false;
        }

        usuarios.put(usuario, contraseña);
        amigos.put(usuario, new HashSet<>());
        solicitudes.put(usuario, new HashSet<>());
        
        guardarDatos();
        System.out.println("[Registro Exitoso] Usuario: " + usuario);
        return true;
    }

    @Override
    public synchronized boolean login(String usuario, String contraseña, ICliente clienteRef) throws RemoteException {
        if (!usuarios.containsKey(usuario)) {
            System.out.println("[Login Fallido] Usuario no existe: " + usuario);
            return false;
        }

        if (!usuarios.get(usuario).equals(contraseña)) {
            System.out.println("[Login Fallido] Contraseña incorrecta para: " + usuario);
            return false;
        }

        if (enLinea.containsKey(usuario)) {
            System.out.println("[Login Fallido] Usuario ya conectado: " + usuario);
            return false;
        }

        enLinea.put(usuario, clienteRef);
        System.out.println("[Login Exitoso] Usuario: " + usuario);

        // Notificar a amigos y enviar notificaciones pendientes
        notificarConexionAmigos(usuario, clienteRef);
        enviarNotificacionesPendientes(usuario, clienteRef);

        return true;
    }

    private void notificarConexionAmigos(String usuario, ICliente clienteRef) {
        Set<String> misAmigos = amigos.getOrDefault(usuario, Collections.emptySet());
        
        for (String amigo : misAmigos) {
            ICliente stubAmigo = enLinea.get(amigo);
            if (stubAmigo != null) {
                try {
                    // Notificar al amigo que este usuario se conectó
                    stubAmigo.notificarConexion(usuario);
                    // Notificar a este usuario que su amigo está conectado
                    if (clienteRef != null) {
                        clienteRef.notificarConexion(amigo);
                    }
                } catch (RemoteException ex) {
                    System.err.println("Error notificando conexión a " + amigo + ": " + ex.getMessage());
                }
            }
        }
    }

    private void enviarNotificacionesPendientes(String usuario, ICliente clienteRef) {
        Set<String> pendientes = solicitudes.getOrDefault(usuario, Collections.emptySet());
        if (clienteRef != null && !pendientes.isEmpty()) {
            for (String solicitante : new HashSet<>(pendientes)) {
                try {
                    clienteRef.recibirSolicitudAmistad(solicitante);
                } catch (RemoteException ex) {
                    System.err.println("Error enviando notificación a " + usuario + ": " + ex.getMessage());
                }
            }
        }
    }

    @Override
    public synchronized void logout(String usuario) throws RemoteException {
        if (enLinea.remove(usuario) != null) {
            System.out.println("[Logout] Usuario: " + usuario);
            notificarDesconexionAmigos(usuario);
        }
    }

    private void notificarDesconexionAmigos(String usuario) {
        for (String amigo : amigos.getOrDefault(usuario, Collections.emptySet())) {
            ICliente stubAmigo = enLinea.get(amigo);
            if (stubAmigo != null) {
                try {
                    stubAmigo.notificarDesconexion(usuario);
                } catch (RemoteException ex) {
                    System.err.println("Error notificando desconexión a " + amigo + ": " + ex.getMessage());
                }
            }
        }
    }

    @Override
    public synchronized List<String> obtenerAmigosEnLinea(String usuario) throws RemoteException {
        List<String> amigosConectados = new ArrayList<>();
        Set<String> misAmigos = amigos.getOrDefault(usuario, Collections.emptySet());
        
        for (String amigo : misAmigos) {
            if (enLinea.containsKey(amigo)) {
                amigosConectados.add(amigo);
            }
        }
        return amigosConectados;
    }

    @Override
    public synchronized ICliente obtenerReferenciaCliente(String usuario) throws RemoteException {
        return enLinea.get(usuario);
    }

    @Override
    public synchronized boolean enviarSolicitudAmistad(String deUsuario, String aUsuario) throws RemoteException {
        // Validaciones
        if (!usuarios.containsKey(aUsuario)) {
            System.out.println("[Solicitud Fallida] Usuario destino no existe: " + aUsuario);
            return false;
        }

        if (deUsuario.equals(aUsuario)) {
            System.out.println("[Solicitud Fallida] Usuario no puede enviarse solicitud a sí mismo: " + deUsuario);
            return false;
        }

        Set<String> amigosDelRemitente = amigos.getOrDefault(deUsuario, Collections.emptySet());
        if (amigosDelRemitente.contains(aUsuario)) {
            System.out.println("[Solicitud Fallida] Ya son amigos: " + deUsuario + " -> " + aUsuario);
            return false;
        }

        // Agregar solicitud
        solicitudes.computeIfAbsent(aUsuario, k -> new HashSet<>()).add(deUsuario);
        
        // Notificar al usuario destino si está conectado
        ICliente receptor = enLinea.get(aUsuario);
        if (receptor != null) {
            try {
                receptor.recibirSolicitudAmistad(deUsuario);
            } catch (RemoteException ex) {
                System.err.println("Error notificando solicitud a " + aUsuario + ": " + ex.getMessage());
            }
        }

        guardarDatos();
        System.out.println("[Solicitud Enviada] " + deUsuario + " -> " + aUsuario);
        return true;
    }

    @Override
    public synchronized boolean aceptarSolicitudAmistad(String usuario, String amigo) throws RemoteException {
        Set<String> pendientes = solicitudes.getOrDefault(usuario, new HashSet<>());
        if (!pendientes.contains(amigo)) {
            System.out.println("[Aceptación Fallida] Solicitud no encontrada: " + amigo + " -> " + usuario);
            return false;
        }

        // Remover solicitud y establecer amistad bidireccional
        pendientes.remove(amigo);
        amigos.computeIfAbsent(usuario, k -> new HashSet<>()).add(amigo);
        amigos.computeIfAbsent(amigo, k -> new HashSet<>()).add(usuario);

        // Notificar a ambos usuarios si están conectados
        notificarAmistadAceptada(usuario, amigo);

        guardarDatos();
        System.out.println("[Amistad Establecida] " + usuario + " <-> " + amigo);
        return true;
    }

    private void notificarAmistadAceptada(String usuario1, String usuario2) {
        ICliente stub1 = enLinea.get(usuario1);
        ICliente stub2 = enLinea.get(usuario2);

        if (stub1 != null) {
            try {
                stub1.notificarAmistadAceptada(usuario2);
            } catch (RemoteException ex) {
                System.err.println("Error notificando a " + usuario1 + ": " + ex.getMessage());
            }
        }

        if (stub2 != null) {
            try {
                stub2.notificarAmistadAceptada(usuario1);
            } catch (RemoteException ex) {
                System.err.println("Error notificando a " + usuario2 + ": " + ex.getMessage());
            }
        }
    }

    @Override
    public synchronized List<String> obtenerSolicitudes(String usuario) throws RemoteException {
        Set<String> pendientes = solicitudes.getOrDefault(usuario, new HashSet<>());
        return new ArrayList<>(pendientes);
    }

    // Método adicional para obtener estadísticas del servidor
    public synchronized String obtenerEstadisticas() throws RemoteException {
        return String.format(
            "Usuarios registrados: %d | Usuarios conectados: %d | Relaciones de amistad: %d",
            usuarios.size(), enLinea.size(), 
            amigos.values().stream().mapToInt(Set::size).sum() / 2
        );
    }
}