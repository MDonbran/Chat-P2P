import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.rmi.Naming;

public class Cliente {
    private static IServidor servidor;
    private static ImplCliente implCliente;
    private static String usuario;
    private static JFrame mainFrame;
    private static JTextArea chatArea;
    private static DefaultListModel<String> modeloAmigos;
    private static JList<String> listaAmigos;

    public static void main(String[] args) {
        // Iniciar configuración de conexión
        SwingUtilities.invokeLater(() -> mostrarConfigConexion());
    }

    private static void mostrarConfigConexion() {
        // Mostrar diálogo para configurar la conexión al servidor
        JDialog configDialog = new JDialog((JFrame) null, "Configuración", true);
        configDialog.setLayout(new GridLayout(3, 2, 5, 5));
        configDialog.setSize(300, 150);
        configDialog.setLocationRelativeTo(null);

        // Campos de entrada para IP y puerto (con valores por defecto)
        JTextField tfIp = new JTextField("localhost");
        JTextField tfPuerto = new JTextField("1099");
        
        // Etiquetas y campos
        configDialog.add(new JLabel("IP Servidor:"));
        configDialog.add(tfIp);
        configDialog.add(new JLabel("Puerto:"));
        configDialog.add(tfPuerto);
        configDialog.add(new JLabel());
        
        // Botón para conectar al servidor
        JButton btnConectar = new JButton("Conectar");
        configDialog.add(btnConectar);

        btnConectar.addActionListener(e -> {
            String ip = tfIp.getText().trim();
            String puerto = tfPuerto.getText().trim();
            conectarServidor(ip, puerto, configDialog);
        });

        configDialog.setVisible(true);
    }

    private static void conectarServidor(String ip, String puerto, JDialog dialog) {
        // Intentar conectar al servidor RMI
        try {
            // Construir la URL RMI
            String rmiUrl = "rmi://" + ip + ":" + puerto + "/ChatServidor";
            servidor = (IServidor) Naming.lookup(rmiUrl);
            dialog.dispose();
            // Mostrar diálogo de login/registro
            mostrarLogin();
        } catch (Exception e) {
            JOptionPane.showMessageDialog(dialog, "Error conectando: " + e.getMessage());
        }
    }

    private static void mostrarLogin() {
        // Mostrar diálogo de login y registro
        JDialog loginDialog = new JDialog((JFrame) null, "Login", true);
        loginDialog.setLayout(new GridLayout(3, 2, 5, 5));
        loginDialog.setSize(300, 150);
        loginDialog.setLocationRelativeTo(null);

        JTextField tfUser = new JTextField();
        JPasswordField pfPass = new JPasswordField();
        
        loginDialog.add(new JLabel("Usuario:"));
        loginDialog.add(tfUser);
        loginDialog.add(new JLabel("Contraseña:"));
        loginDialog.add(pfPass);
        
        JButton btnLogin = new JButton("Login");
        JButton btnRegistro = new JButton("Registro");
        loginDialog.add(btnLogin);
        loginDialog.add(btnRegistro);

        btnLogin.addActionListener(e -> {
            usuario = tfUser.getText().trim();
            String contraseña = new String(pfPass.getPassword());
            // Manejar login
            manejarLogin(usuario, contraseña, false, loginDialog);
        });

        btnRegistro.addActionListener(e -> {
            usuario = tfUser.getText().trim();
            String contraseña = new String(pfPass.getPassword());
            // Manejar registro
            manejarLogin(usuario, contraseña, true, loginDialog);
        });

        loginDialog.setVisible(true);
    }

    private static void manejarLogin(String user, String password, boolean esRegistro, JDialog dialog) {
        // Validar entradas
        if (user.isEmpty() || password.isEmpty()) {
            JOptionPane.showMessageDialog(dialog, "Usuario y contraseña requeridos");
            return;
        }
        // Intentar login o registro
        try {
            if (esRegistro) {
                // Registrar nuevo usuario
                boolean success = servidor.registrarUsuario(user, password);
                if (success) {
                    JOptionPane.showMessageDialog(dialog, "Registro exitoso");
                } else {
                    JOptionPane.showMessageDialog(dialog, "Usuario ya existe");
                }
            } else {
                // Preparar UI principal
                prepararUI();
                // Crear referencia del cliente
                implCliente = new ImplCliente(user, chatArea, modeloAmigos, servidor);
                boolean logged = servidor.login(user, password, implCliente);
                // Manejar resultado del login
                if (logged) {
                    usuario = user;
                    dialog.dispose();
                    chatArea.append("Conectado como: " + usuario + "\n");
                    implCliente.actualizarAmigos();
                    mainFrame.setVisible(true);
                } else {
                    JOptionPane.showMessageDialog(dialog, "Credenciales incorrectas");
                }
            }
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(dialog, "Error: " + ex.getMessage());
        }
    }

    private static void prepararUI() {
        // Configurar la interfaz principal del cliente
        mainFrame = new JFrame("Chat - " + usuario);
        mainFrame.setDefaultCloseOperation(JFrame.DO_NOTHING_ON_CLOSE);
        mainFrame.setSize(800, 500);
        mainFrame.setLayout(new BorderLayout());

        chatArea = new JTextArea();
        chatArea.setEditable(false);
        JScrollPane scroll = new JScrollPane(chatArea);
        mainFrame.add(scroll, BorderLayout.CENTER);

        modeloAmigos = new DefaultListModel<>();
        listaAmigos = new JList<>(modeloAmigos);
        JScrollPane scrollAmigos = new JScrollPane(listaAmigos);
        scrollAmigos.setPreferredSize(new Dimension(200, 0));
        scrollAmigos.setBorder(BorderFactory.createTitledBorder("Amigos Conectados"));
        mainFrame.add(scrollAmigos, BorderLayout.EAST);

        JPanel bottomPanel = new JPanel(new BorderLayout());
        JTextField tfMsg = new JTextField();
        JButton btnEnviar = new JButton("Enviar");
        bottomPanel.add(tfMsg, BorderLayout.CENTER);
        bottomPanel.add(btnEnviar, BorderLayout.EAST);
        mainFrame.add(bottomPanel, BorderLayout.SOUTH);

        JToolBar toolBar = new JToolBar();
        JButton btnBuscar = new JButton("Buscar");
        JButton btnSolicitudes = new JButton("Solicitudes");
        JButton btnChat = new JButton("Chat");
        JButton btnContrasena = new JButton("Cambiar Contraseña");
        JButton btnSalir = new JButton("Salir");
        
        toolBar.add(btnBuscar);
        toolBar.add(btnSolicitudes);
        toolBar.add(btnChat);
        toolBar.add(btnContrasena);
        toolBar.add(btnSalir);
        mainFrame.add(toolBar, BorderLayout.NORTH);

        btnEnviar.addActionListener(e -> implCliente.enviarMensajeRapido(listaAmigos.getSelectedValue(), tfMsg));
        tfMsg.addActionListener(e -> implCliente.enviarMensajeRapido(listaAmigos.getSelectedValue(), tfMsg));

        btnBuscar.addActionListener(e -> implCliente.buscarUsuario());
        btnSolicitudes.addActionListener(e -> implCliente.gestionarSolicitudes());
        btnChat.addActionListener(e -> implCliente.abrirChatPrivado(listaAmigos.getSelectedValue()));
        btnContrasena.addActionListener(e -> implCliente.cambiarContrasena());
        btnSalir.addActionListener(e -> salir());

        mainFrame.addWindowListener(new WindowAdapter() {
            public void windowClosing(WindowEvent e) {
                salir();
            }
        });

        mainFrame.setLocationRelativeTo(null);
    }

    private static void salir() {
        // Manejar salida del cliente
        try {
            servidor.logout(usuario);
        } catch (Exception ex) {}
        System.exit(0);
    }
}