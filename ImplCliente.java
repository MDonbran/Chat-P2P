import java.rmi.server.UnicastRemoteObject;
import java.rmi.RemoteException;
import javax.swing.*;
import java.awt.*;

public class ImplCliente extends UnicastRemoteObject implements ICliente {
    private final String usuario;
    private final JTextArea chatArea;
    private final DefaultListModel<String> modeloAmigos;
    private final IServidor servidor;

    public ImplCliente(String usuario, JTextArea chatArea, DefaultListModel<String> modeloAmigos, IServidor servidor) throws RemoteException {
        super();
        this.usuario = usuario;
        this.chatArea = chatArea;
        this.modeloAmigos = modeloAmigos;
        this.servidor = servidor;
    }

    @Override
    public void recibirMensaje(String origen, String mensaje) throws RemoteException {
        // Actualizar área de chat con el mensaje recibido
        SwingUtilities.invokeLater(() -> chatArea.append(origen + ": " + mensaje + "\n"));
    }

    @Override
    public void notificarConexion(String usuario) throws RemoteException {
        // Actualizar lista de amigos y área de chat al recibir notificación de conexión
        SwingUtilities.invokeLater(() -> {
            if (!modeloAmigos.contains(usuario)) modeloAmigos.addElement(usuario);
            chatArea.append("[Conectado] " + usuario + "\n");
        });
    }

    @Override
    public void notificarDesconexion(String usuario) throws RemoteException {
        // Actualizar lista de amigos y área de chat al recibir notificación de desconexión
        SwingUtilities.invokeLater(() -> {
            modeloAmigos.removeElement(usuario);
            chatArea.append("[Desconectado] " + usuario + "\n");
        });
    }

    @Override
    public void recibirSolicitudAmistad(String deUsuario) throws RemoteException {
        // Mostrar notificación de solicitud de amistad
        SwingUtilities.invokeLater(() -> chatArea.append("[Solicitud] " + deUsuario + "\n"));
    }

    @Override
    public void notificarAmistadAceptada(String usuario) throws RemoteException {
        // Actualizar lista de amigos y área de chat al recibir notificación de aceptación de amistad
        SwingUtilities.invokeLater(() -> {
            if (!modeloAmigos.contains(usuario)) modeloAmigos.addElement(usuario);
            chatArea.append("[Amigo] " + usuario + "\n");
        });
    }

    public void enviarMensajeRapido(String dest, JTextField tfMsg) {
        // Enviar mensaje rápido al amigo seleccionado
        if (dest == null) {
            JOptionPane.showMessageDialog(null, "Selecciona un amigo");
            return;
        }
        // Obtener mensaje del campo de texto
        String msg = tfMsg.getText().trim();
        if (msg.isEmpty()) return;
        
        try {
            // Obtener referencia del cliente receptor y enviar mensaje
            ICliente receptor = servidor.obtenerReferenciaCliente(dest);
            // Verificar si el receptor está en línea
            if (receptor != null) {
                receptor.recibirMensaje(usuario, msg);
                chatArea.append("Tú -> " + dest + ": " + msg + "\n");
                tfMsg.setText("");
            } else {
                chatArea.append(dest + " no conectado\n");
            }
        } catch (Exception ex) {
            chatArea.append("Error enviando\n");
        }
    }

    public void buscarUsuario() {
        // Solicitar al usuario el nombre del usuario al que desea enviar una solicitud de amistad
        String target = JOptionPane.showInputDialog("Usuario para solicitud:");
        // Validar entrada
        if (target == null || target.trim().isEmpty()) return;
        // Evitar auto-solicitudes
        target = target.trim();
        if (target.equals(usuario)) {
            JOptionPane.showMessageDialog(null, "No puedes agregarte a ti mismo");
            return;
        }
        // Enviar solicitud de amistad al servidor
        try {
            boolean ok = servidor.enviarSolicitudAmistad(usuario, target);
            if (ok) {
                chatArea.append("Solicitud enviada a " + target + "\n");
            } else {
                chatArea.append("Error enviando solicitud\n");
            }
        } catch (Exception ex) {
            chatArea.append("Error enviando solicitud\n");
        }
    }

    public void gestionarSolicitudes() {
        // Obtener y gestionar solicitudes de amistad pendientes
        try {
            java.util.List<String> pendientes = servidor.obtenerSolicitudes(usuario);
            if (pendientes.isEmpty()) {
                JOptionPane.showMessageDialog(null, "No hay solicitudes");
                return;
            }
            // Mostrar diálogo para seleccionar solicitud
            String elegido = (String) JOptionPane.showInputDialog(null, 
                "Elige solicitud:", "Solicitudes", 
                JOptionPane.QUESTION_MESSAGE, null, pendientes.toArray(), pendientes.get(0));
            // Aceptar solicitud seleccionada
            if (elegido != null) {
                boolean ok = servidor.aceptarSolicitudAmistad(usuario, elegido);
                if (ok) {
                    chatArea.append("Aceptada solicitud de " + elegido + "\n");
                    actualizarAmigos();
                }
            }
        } catch (Exception ex) {
            chatArea.append("Error gestionando\n");
        }
    }

    public void abrirChatPrivado(String dest) {
        // Abrir ventana de chat privado con el amigo seleccionado
        if (dest == null) {
            JOptionPane.showMessageDialog(null, "Selecciona un amigo");
            return;
        }
        // Configurar ventana de chat privado
        JFrame chatFrame = new JFrame("Chat con " + dest);
        chatFrame.setSize(400, 300);
        chatFrame.setLayout(new BorderLayout());

        JTextArea area = new JTextArea();
        area.setEditable(false);
        JTextField input = new JTextField();
        JButton btn = new JButton("Enviar");
        
        chatFrame.add(new JScrollPane(area), BorderLayout.CENTER);
        JPanel p = new JPanel(new BorderLayout());
        p.add(input, BorderLayout.CENTER);
        p.add(btn, BorderLayout.EAST);
        chatFrame.add(p, BorderLayout.SOUTH);

        btn.addActionListener(e -> enviarMensajePrivado(dest, input, area));
        input.addActionListener(e -> enviarMensajePrivado(dest, input, area));

        chatFrame.setVisible(true);
    }

    private void enviarMensajePrivado(String dest, JTextField input, JTextArea area) {
        // Enviar mensaje privado al amigo seleccionado
        String msg = input.getText().trim();
        if (msg.isEmpty()) return;
        // Obtener referencia del cliente receptor y enviar mensaje
        try {
            ICliente receptor = servidor.obtenerReferenciaCliente(dest);
            // Verificar si el receptor está en línea
            if (receptor != null) {
                receptor.recibirMensaje(usuario, msg);
                area.append("Tú: " + msg + "\n");
                input.setText("");
            } else {
                area.append(dest + " no conectado\n");
            }
        } catch (Exception ex) {
            area.append("Error enviando\n");
        }
    }

    public void cambiarContrasena() {
        // Mostrar diálogo para cambiar la contraseña
        JPanel panel = new JPanel(new GridLayout(3, 2));
        JPasswordField pfVieja = new JPasswordField();
        JPasswordField pfNueva = new JPasswordField();
        JPasswordField pfConfirmar = new JPasswordField();
        
        panel.add(new JLabel("Contraseña actual:"));
        panel.add(pfVieja);
        panel.add(new JLabel("Nueva contraseña:"));
        panel.add(pfNueva);
        panel.add(new JLabel("Confirmar nueva:"));
        panel.add(pfConfirmar);
        // Mostrar diálogo para cambiar la contraseña
        int result = JOptionPane.showConfirmDialog(null, panel, "Cambiar Contraseña", 
            JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        // Procesar cambio de contraseña
        if (result == JOptionPane.OK_OPTION) {
            String vieja = new String(pfVieja.getPassword());
            String nueva = new String(pfNueva.getPassword());
            String confirmar = new String(pfConfirmar.getPassword());
            // Validar entradas
            if (!nueva.equals(confirmar)) {
                JOptionPane.showMessageDialog(null, "Las contraseñas no coinciden");
                return;
            }
            // Enviar solicitud de cambio de contraseña al servidor
            try {
                boolean ok = servidor.cambiarContrasena(usuario, vieja, nueva);
                // Mostrar resultado del cambio
                if (ok) {
                    JOptionPane.showMessageDialog(null, "Contraseña cambiada exitosamente");
                } else {
                    JOptionPane.showMessageDialog(null, "Error al cambiar contraseña");
                }
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(null, "Error: " + ex.getMessage());
            }
        }
    }

    public void actualizarAmigos() {
        // Actualizar la lista de amigos en línea
        try {
            modeloAmigos.clear();
            java.util.List<String> online = servidor.obtenerAmigosEnLinea(usuario);
            for (String amigo : online) {
                modeloAmigos.addElement(amigo);
            }
        } catch (Exception ex) {
            chatArea.append("Error actualizando amigos\n");
        }
    }
}