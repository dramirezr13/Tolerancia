package org.vinni.cliente.gui;

import javax.swing.*;
import java.io.*;
import java.net.Socket;
import java.util.Properties;

public class PrincipalCli extends javax.swing.JFrame {

    private String HOST;
    private int PORT;
    private int maxAttempts;
    private int delaySeconds;

    private Socket socket;
    private PrintWriter out;
    private BufferedReader in;

    public PrincipalCli() {
        cargarPropiedades();
        initComponents();
    }

    // === Cargar parámetros desde config.properties ===
    private void cargarPropiedades() {
        Properties props = new Properties();
        try (InputStream input = getClass().getClassLoader().getResourceAsStream("config.properties")) {
            if (input != null) {
                props.load(input);
                HOST = props.getProperty("server.host", "localhost");
                PORT = Integer.parseInt(props.getProperty("server.port", "12345"));
                maxAttempts = Integer.parseInt(props.getProperty("retry.maxAttempts", "5"));
                delaySeconds = Integer.parseInt(props.getProperty("retry.delaySeconds", "3"));
            } else {
                JOptionPane.showMessageDialog(this,
                        "⚠ No se encontró config.properties, usando valores por defecto.");
                HOST = "localhost";
                PORT = 12345;
                maxAttempts = 5;
                delaySeconds = 3;
            }
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    // === Intentar conectar con el servidor ===
    private void conectar() {
        JOptionPane.showMessageDialog(this, "Intentando conectar con servidor...");

        new Thread(() -> {
            int attempts = 0;
            boolean conectado = false;

            while (attempts < maxAttempts && !conectado) {
                try {
                    socket = new Socket(HOST, PORT);
                    out = new PrintWriter(socket.getOutputStream(), true);
                    in = new BufferedReader(new InputStreamReader(socket.getInputStream()));

                    mensajesTxt.append("✅ Conectado al servidor\n");

                    // Hilo para escuchar mensajes del servidor
                    new Thread(this::escucharServidor).start();

                    conectado = true;

                } catch (IOException e) {
                    attempts++;
                    mensajesTxt.append("❌ Fallo al conectar. Intento " + attempts + " de " + maxAttempts + "\n");
                    try {
                        Thread.sleep(delaySeconds * 1000L);
                    } catch (InterruptedException ignored) {}
                }
            }

            if (!conectado) {
                JOptionPane.showMessageDialog(this,
                        "No fue posible conectarse al servidor tras " + maxAttempts + " intentos.");
            }
        }).start();
    }

    // === Escuchar mensajes del servidor ===
    private void escucharServidor() {
        try {
            String fromServer;
            while ((fromServer = in.readLine()) != null) {
                mensajesTxt.append("Servidor: " + fromServer + "\n");
            }
        } catch (IOException ex) {
            mensajesTxt.append("❌ Conexión perdida. Intentando reconectar...\n");
            reconectar();
        }
    }

    // === Intentar reconectar cuando el servidor se cae ===
    private void reconectar() {
        int attempts = 0;
        boolean reconectado = false;

        while (attempts < maxAttempts && !reconectado) {
            try {
                Thread.sleep(delaySeconds * 1000L);
                socket = new Socket(HOST, PORT);
                out = new PrintWriter(socket.getOutputStream(), true);
                in = new BufferedReader(new InputStreamReader(socket.getInputStream()));
                mensajesTxt.append("🔄 Reconectado al servidor\n");

                // Vuelve a escuchar
                new Thread(this::escucharServidor).start();

                reconectado = true;
            } catch (IOException | InterruptedException e) {
                attempts++;
                mensajesTxt.append("Reintento de reconexión " + attempts + " de " + maxAttempts + "\n");
            }
        }

        if (!reconectado) {
            JOptionPane.showMessageDialog(this,
                    "No fue posible reconectarse al servidor tras " + maxAttempts + " intentos.");
        }
    }

    // === Enviar mensajes al servidor ===
    private void enviarMensaje() {
        if (out != null) {
            out.println(mensajeTxt.getText());
            mensajeTxt.setText("");
        } else {
            JOptionPane.showMessageDialog(this, "⚠ No estás conectado al servidor.");
        }
    }

    // === Código de la interfaz gráfica (igual que el tuyo con ligeros ajustes) ===
    @SuppressWarnings("unchecked")
    private void initComponents() {
        this.setTitle("Cliente TCP Tolerante a Fallos");
        bConectar = new javax.swing.JButton();
        jLabel1 = new javax.swing.JLabel();
        jScrollPane1 = new javax.swing.JScrollPane();
        mensajesTxt = new javax.swing.JTextArea();
        mensajeTxt = new javax.swing.JTextField();
        jLabel2 = new javax.swing.JLabel();
        btEnviar = new javax.swing.JButton();

        setDefaultCloseOperation(javax.swing.WindowConstants.EXIT_ON_CLOSE);
        getContentPane().setLayout(null);

        bConectar.setText("Conectar");
        bConectar.addActionListener(evt -> conectar());
        getContentPane().add(bConectar);
        bConectar.setBounds(260, 40, 210, 40);

        jLabel1.setText("Cliente TCP Distribuidos");
        getContentPane().add(jLabel1);
        jLabel1.setBounds(110, 10, 250, 17);

        mensajesTxt.setColumns(20);
        mensajesTxt.setRows(5);
        mensajesTxt.setEnabled(false);
        jScrollPane1.setViewportView(mensajesTxt);
        getContentPane().add(jScrollPane1);
        jScrollPane1.setBounds(30, 210, 410, 110);

        getContentPane().add(mensajeTxt);
        mensajeTxt.setBounds(40, 120, 350, 30);

        jLabel2.setText("Mensaje:");
        getContentPane().add(jLabel2);
        jLabel2.setBounds(20, 90, 120, 30);

        btEnviar.setText("Enviar");
        btEnviar.addActionListener(evt -> enviarMensaje());
        getContentPane().add(btEnviar);
        btEnviar.setBounds(327, 160, 120, 27);

        setSize(new java.awt.Dimension(491, 375));
        setLocationRelativeTo(null);
    }

    // === Main ===
    public static void main(String args[]) {
        java.awt.EventQueue.invokeLater(() -> new PrincipalCli().setVisible(true));
    }

    // === Variables ===
    private javax.swing.JButton bConectar;
    private javax.swing.JButton btEnviar;
    private javax.swing.JLabel jLabel1;
    private javax.swing.JLabel jLabel2;
    private javax.swing.JScrollPane jScrollPane1;
    private javax.swing.JTextArea mensajesTxt;
    private javax.swing.JTextField mensajeTxt;
}
