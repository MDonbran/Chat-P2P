import java.rmi.server.UnicastRemoteObject;
import java.rmi.RemoteException;
import javax.swing.*;

public class ImplCliente extends UnicastRemoteObject implements ICliente {
    private final String usuario;
    private final JTextArea chatArea;
    private final DefaultListModel<String> modeloAmigos;

    public ImplCliente(String usuario, JTextArea chatArea, DefaultListModel<String> modeloAmigos) throws RemoteException {
        super();
        this.usuario = usuario;
        this.chatArea = chatArea;
        this.modeloAmigos = modeloAmigos;
    }

    @Override
    public void recibirMensaje(String origen, String mensaje) throws RemoteException {
        SwingUtilities.invokeLater(() -> chatArea.append(origen + ": " + mensaje + "\n"));
    }

    @Override
    public void notificarConexion(String usuario) throws RemoteException {
        SwingUtilities.invokeLater(() -> {
            if (!modeloAmigos.contains(usuario)) modeloAmigos.addElement(usuario);
            chatArea.append("[Conexión] " + usuario + " se ha conectado\n");
        });
    }

    @Override
    public void notificarDesconexion(String usuario) throws RemoteException {
        SwingUtilities.invokeLater(() -> {
            modeloAmigos.removeElement(usuario);
            chatArea.append("[Desconexión] " + usuario + " se ha desconectado\n");
        });
    }

    @Override
    public void recibirSolicitudAmistad(String deUsuario) throws RemoteException {
        SwingUtilities.invokeLater(() -> chatArea.append("[Solicitud] " + deUsuario + " te envió una solicitud\n"));
    }

    @Override
    public void notificarAmistadAceptada(String usuario) throws RemoteException {
        SwingUtilities.invokeLater(() -> {
            if (!modeloAmigos.contains(usuario)) modeloAmigos.addElement(usuario);
            chatArea.append("[Amistad] " + usuario + " aceptó tu solicitud\n");
        });
    }
}
