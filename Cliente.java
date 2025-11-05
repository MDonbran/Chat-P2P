import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.rmi.Naming;
import java.util.List;

public class Cliente {
    private static IServidor servidor;
    private static ImplCliente implCliente;
    private static String usuario;
    
    // UI components
    private static JFrame mainFrame;
    private static JTextArea chatArea;
    private static DefaultListModel<String> modeloAmigos;
    private static JList<String> listaAmigos;
    private static JLabel statusLabel;

    public static void main(String[] args) {
        connectToServer();
    }

    private static void connectToServer() {
        try {
            servidor = (IServidor) Naming.lookup("rmi://localhost:1099/ChatServidor");
            SwingUtilities.invokeLater(Cliente::showLoginDialog);
        } catch (Exception e) {
            JOptionPane.showMessageDialog(null, 
                "No se pudo conectar al servidor RMI.\nAsegúrate de que el servidor esté ejecutándose.\nError: " + e.getMessage());
            System.exit(1);
        }
    }

    private static void showLoginDialog() {
        JDialog loginDialog = new JDialog((JFrame) null, "Sistema de Mensajería", true);
        loginDialog.setLayout(new BorderLayout());
        loginDialog.setSize(350, 200);
        loginDialog.setLocationRelativeTo(null);

        JPanel panel = new JPanel(new GridLayout(3, 2, 5, 5));
        panel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        
        JTextField tfUser = new JTextField();
        JPasswordField pfPass = new JPasswordField();
        
        panel.add(new JLabel("Usuario:"));
        panel.add(tfUser);
        panel.add(new JLabel("Contraseña:"));
        panel.add(pfPass);
        panel.add(new JLabel()); // espacio vacío
        JCheckBox showPassword = new JCheckBox("Mostrar contraseña");
        panel.add(showPassword);

        showPassword.addActionListener(e -> {
            pfPass.setEchoChar(showPassword.isSelected() ? (char) 0 : '•');
        });

        JPanel buttonPanel = new JPanel(new FlowLayout());
        JButton btnLogin = new JButton("Iniciar Sesión");
        JButton btnRegister = new JButton("Registrarse");
        JButton btnExit = new JButton("Salir");

        buttonPanel.add(btnLogin);
        buttonPanel.add(btnRegister);
        buttonPanel.add(btnExit);

        loginDialog.add(panel, BorderLayout.CENTER);
        loginDialog.add(buttonPanel, BorderLayout.SOUTH);

        // Acciones de los botones
        btnLogin.addActionListener(e -> {
            usuario = tfUser.getText().trim();
            String contraseña = new String(pfPass.getPassword());
            handleLogin(usuario, contraseña, false, loginDialog);
        });

        btnRegister.addActionListener(e -> {
            usuario = tfUser.getText().trim();
            String contraseña = new String(pfPass.getPassword());
            handleLogin(usuario, contraseña, true, loginDialog);
        });

        btnExit.addActionListener(e -> System.exit(0));

        // Enter para login
        tfUser.addActionListener(e -> pfPass.requestFocus());
        pfPass.addActionListener(e -> btnLogin.doClick());

        loginDialog.setVisible(true);
    }

    private static void handleLogin(String user, String password, boolean isRegister, JDialog dialog) {
        if (user.isEmpty() || password.isEmpty()) {
            JOptionPane.showMessageDialog(dialog, "Usuario y contraseña son requeridos.");
            return;
        }

        try {
            if (isRegister) {
                boolean success = servidor.registrarUsuario(user, password);
                if (success) {
                    JOptionPane.showMessageDialog(dialog, "Registro exitoso. Ahora puedes iniciar sesión.");
                } else {
                    JOptionPane.showMessageDialog(dialog, "El usuario ya existe.");
                }
            } else {
                prepareMainUI();
                implCliente = new ImplCliente(user, chatArea, modeloAmigos);
                boolean logged = servidor.login(user, password, implCliente);
                
                if (logged) {
                    usuario = user;
                    dialog.dispose();
                    chatArea.append("=== Conectado como: " + usuario + " ===\n");
                    actualizarAmigos();
                    mainFrame.setVisible(true);
                } else {
                    JOptionPane.showMessageDialog(dialog, "Credenciales incorrectas.");
                }
            }
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(dialog, "Error: " + ex.getMessage());
            ex.printStackTrace();
        }
    }

    private static void prepareMainUI() {
        mainFrame = new JFrame("Chat - " + usuario);
        mainFrame.setDefaultCloseOperation(JFrame.DO_NOTHING_ON_CLOSE);
        mainFrame.setSize(800, 500);
        mainFrame.setLayout(new BorderLayout());

        // Panel de estado
        statusLabel = new JLabel(" Conectando...");
        statusLabel.setBorder(BorderFactory.createLoweredBevelBorder());
        mainFrame.add(statusLabel, BorderLayout.SOUTH);

        // Área de chat
        chatArea = new JTextArea();
        chatArea.setEditable(false);
        chatArea.setFont(new Font("Monospaced", Font.PLAIN, 12));
        JScrollPane scroll = new JScrollPane(chatArea);
        mainFrame.add(scroll, BorderLayout.CENTER);

        // Lista de amigos
        modeloAmigos = new DefaultListModel<>();
        listaAmigos = new JList<>(modeloAmigos);
        listaAmigos.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        listaAmigos.setFont(new Font("SansSerif", Font.PLAIN, 12));
        
        JScrollPane scrollAmigos = new JScrollPane(listaAmigos);
        scrollAmigos.setPreferredSize(new Dimension(200, 0));
        scrollAmigos.setBorder(BorderFactory.createTitledBorder("Amigos Conectados"));
        mainFrame.add(scrollAmigos, BorderLayout.EAST);

        // Panel de envío de mensajes
        JPanel bottomPanel = new JPanel(new BorderLayout());
        JTextField tfMsg = new JTextField();
        JButton btnEnviar = new JButton("Enviar");
        btnEnviar.setPreferredSize(new Dimension(80, 30));
        
        bottomPanel.add(tfMsg, BorderLayout.CENTER);
        bottomPanel.add(btnEnviar, BorderLayout.EAST);
        mainFrame.add(bottomPanel, BorderLayout.SOUTH);

        // Barra de herramientas
        JToolBar toolBar = new JToolBar();
        toolBar.setFloatable(false);
        
        JButton btnBuscar = new JButton("Buscar Usuario");
        JButton btnSolicitudes = new JButton("Solicitudes Pendientes");
        JButton btnChat = new JButton("Chat Privado");
        JButton btnActualizar = new JButton("Actualizar");
        JButton btnSalir = new JButton("Salir");

        toolBar.add(btnBuscar);
        toolBar.add(btnSolicitudes);
        toolBar.add(btnChat);
        toolBar.add(btnActualizar);
        toolBar.add(Box.createHorizontalGlue());
        toolBar.add(btnSalir);

        mainFrame.add(toolBar, BorderLayout.NORTH);

        // Listeners
        btnEnviar.addActionListener(e -> enviarMensajeRapido(tfMsg));
        tfMsg.addActionListener(e -> enviarMensajeRapido(tfMsg));

        btnBuscar.addActionListener(e -> buscarUsuario());
        btnSolicitudes.addActionListener(e -> gestionarSolicitudes());
        btnChat.addActionListener(e -> abrirChatPrivado());
        btnActualizar.addActionListener(e -> actualizarAmigos());
        btnSalir.addActionListener(e -> salir());

        mainFrame.addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                salir();
            }
        });

        // Centrar ventana
        mainFrame.setLocationRelativeTo(null);
    }

    private static void enviarMensajeRapido(JTextField tfMsg) {
        String dest = listaAmigos.getSelectedValue();
        if (dest == null) {
            JOptionPane.showMessageDialog(mainFrame, "Selecciona un amigo de la lista.");
            return;
        }
        
        String msg = tfMsg.getText().trim();
        if (msg.isEmpty()) return;
        
        try {
            ICliente receptor = servidor.obtenerReferenciaCliente(dest);
            if (receptor != null) {
                receptor.recibirMensaje(usuario, msg);
                chatArea.append("Tú -> " + dest + ": " + msg + "\n");
                tfMsg.setText("");
            } else {
                chatArea.append("[Error] " + dest + " no está conectado.\n");
            }
        } catch (Exception ex) {
            chatArea.append("[Error] No se pudo enviar el mensaje.\n");
        }
    }

    private static void buscarUsuario() {
        String target = JOptionPane.showInputDialog(mainFrame, 
            "Ingresa el nombre de usuario para enviar solicitud:", "Buscar Usuario", JOptionPane.QUESTION_MESSAGE);
        
        if (target == null || target.trim().isEmpty()) return;
        
        target = target.trim();
        if (target.equals(usuario)) {
            JOptionPane.showMessageDialog(mainFrame, "No puedes enviarte una solicitud a ti mismo.");
            return;
        }

        try {
            boolean ok = servidor.enviarSolicitudAmistad(usuario, target);
            if (ok) {
                chatArea.append("[Sistema] Solicitud enviada a " + target + "\n");
            } else {
                chatArea.append("[Sistema] No se pudo enviar la solicitud.\n");
            }
        } catch (Exception ex) {
            chatArea.append("[Error] Error al enviar solicitud.\n");
        }
    }

    private static void gestionarSolicitudes() {
        try {
            List<String> pendientes = servidor.obtenerSolicitudes(usuario);
            if (pendientes.isEmpty()) {
                JOptionPane.showMessageDialog(mainFrame, "No tienes solicitudes pendientes.");
                return;
            }

            String mensaje = "Solicitudes pendientes:\n" + String.join("\n", pendientes);
            int option = JOptionPane.showOptionDialog(mainFrame, 
                mensaje, "Solicitudes de Amistad", 
                JOptionPane.YES_NO_OPTION, JOptionPane.INFORMATION_MESSAGE, 
                null, new String[]{"Aceptar Todas", "Gestionar Individualmente"}, "Gestionar Individualmente");

            if (option == 0) {
                // Aceptar todas
                for (String solicitante : pendientes) {
                    servidor.aceptarSolicitudAmistad(usuario, solicitante);
                }
                chatArea.append("[Sistema] Todas las solicitudes aceptadas.\n");
                actualizarAmigos();
            } else if (option == 1) {
                // Gestionar individualmente
                String elegido = (String) JOptionPane.showInputDialog(mainFrame, 
                    "Selecciona una solicitud para aceptar:", "Gestionar Solicitudes",
                    JOptionPane.QUESTION_MESSAGE, null, pendientes.toArray(), pendientes.get(0));
                
                if (elegido != null) {
                    boolean ok = servidor.aceptarSolicitudAmistad(usuario, elegido);
                    if (ok) {
                        chatArea.append("[Sistema] Solicitud de " + elegido + " aceptada.\n");
                        actualizarAmigos();
                    }
                }
            }
        } catch (Exception ex) {
            chatArea.append("[Error] Error gestionando solicitudes.\n");
        }
    }

    private static void abrirChatPrivado() {
        String dest = listaAmigos.getSelectedValue();
        if (dest == null) {
            JOptionPane.showMessageDialog(mainFrame, "Selecciona un amigo de la lista.");
            return;
        }
        abrirVentanaChat(dest);
    }

    private static void abrirVentanaChat(String destinatario) {
        JFrame chatFrame = new JFrame("Chat con " + destinatario);
        chatFrame.setSize(500, 400);
        chatFrame.setLayout(new BorderLayout());
        chatFrame.setLocationRelativeTo(mainFrame);

        JTextArea chatArea = new JTextArea();
        chatArea.setEditable(false);
        chatArea.setFont(new Font("Monospaced", Font.PLAIN, 12));
        
        JTextField inputField = new JTextField();
        JButton sendButton = new JButton("Enviar");
        
        JScrollPane scrollPane = new JScrollPane(chatArea);
        JPanel inputPanel = new JPanel(new BorderLayout());
        inputPanel.add(inputField, BorderLayout.CENTER);
        inputPanel.add(sendButton, BorderLayout.EAST);

        chatFrame.add(scrollPane, BorderLayout.CENTER);
        chatFrame.add(inputPanel, BorderLayout.SOUTH);

        sendButton.addActionListener(e -> enviarMensajePrivado(destinatario, inputField, chatArea));
        inputField.addActionListener(e -> enviarMensajePrivado(destinatario, inputField, chatArea));

        chatFrame.setVisible(true);
    }

    private static void enviarMensajePrivado(String dest, JTextField input, JTextArea area) {
        String msg = input.getText().trim();
        if (msg.isEmpty()) return;
        
        try {
            ICliente receptor = servidor.obtenerReferenciaCliente(dest);
            if (receptor != null) {
                receptor.recibirMensaje(usuario, msg);
                area.append("Tú: " + msg + "\n");
                input.setText("");
            } else {
                area.append("[Sistema] " + dest + " no está conectado.\n");
            }
        } catch (Exception ex) {
            area.append("[Error] No se pudo enviar el mensaje.\n");
        }
    }

    private static void actualizarAmigos() {
        try {
            modeloAmigos.clear();
            List<String> online = servidor.obtenerAmigosEnLinea(usuario);
            for (String amigo : online) {
                modeloAmigos.addElement(amigo);
            }
            statusLabel.setText(" Conectado como: " + usuario + " | Amigos en línea: " + online.size());
        } catch (Exception ex) {
            chatArea.append("[Error] Error al actualizar lista de amigos.\n");
        }
    }

    private static void salir() {
        int confirm = JOptionPane.showConfirmDialog(mainFrame, 
            "¿Estás seguro de que quieres salir?", "Confirmar Salida", 
            JOptionPane.YES_NO_OPTION);
        
        if (confirm == JOptionPane.YES_OPTION) {
            try {
                servidor.logout(usuario);
            } catch (Exception ex) {
                // Ignorar errores al salir
            }
            System.exit(0);
        }
    }
}