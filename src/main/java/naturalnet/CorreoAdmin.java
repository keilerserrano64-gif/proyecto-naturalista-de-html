package naturalnet;

import javax.net.ssl.SSLParameters;
import javax.net.ssl.SSLSocket;
import javax.net.ssl.SSLSocketFactory;
import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Base64;
import java.util.Properties;

final class CorreoAdmin {

    private static final int TIEMPO_MS = 8000;
    private final String host;
    private final String puerto;
    private final String usuario;
    private final String clave;

    CorreoAdmin(Properties config, String cuenta) {
        host = config.getProperty("admin.smtp.host", "smtp.gmail.com").strip();
        puerto = config.getProperty("admin.smtp.puerto", "465").strip();
        usuario = config.getProperty("admin.smtp.usuario", cuenta).strip();
        String configurada = config.getProperty("admin.smtp.clave", "").strip();
        clave = host.equalsIgnoreCase("smtp.gmail.com") ? configurada.replace(" ", "") : configurada;
    }

    static boolean direccionValida(String direccion) {
        return direccion.matches("[A-Za-z0-9.!#$%&'*+/=?^_`{|}~-]+@[A-Za-z0-9-]+(?:\\.[A-Za-z0-9-]+)+");
    }

    boolean configurado() {
        return !host.isEmpty() && direccionValida(usuario) && !clave.isEmpty();
    }

    void notificarIngreso(String destinatario, String cuenta, Instant momento) throws IOException {
        if (!configurado() || !direccionValida(destinatario) || !direccionValida(cuenta)) {
            throw new IOException("Configuración SMTP incompleta.");
        }
        int puertoSmtp;
        try {
            puertoSmtp = Integer.parseInt(puerto);
            if (puertoSmtp < 1 || puertoSmtp > 65535) {
                throw new NumberFormatException();
            }
        } catch (NumberFormatException e) {
            throw new IOException("Puerto SMTP inválido.", e);
        }
        SSLSocketFactory sockets = (SSLSocketFactory) SSLSocketFactory.getDefault();
        try (Socket conexion = new Socket()) {
            conexion.connect(new InetSocketAddress(host, puertoSmtp), TIEMPO_MS);
            try (SSLSocket tls = (SSLSocket) sockets.createSocket(conexion, host, puertoSmtp, true);
                 BufferedReader entrada = new BufferedReader(new InputStreamReader(tls.getInputStream(), StandardCharsets.US_ASCII));
                 BufferedWriter salida = new BufferedWriter(new OutputStreamWriter(tls.getOutputStream(), StandardCharsets.US_ASCII))) {
                tls.setSoTimeout(TIEMPO_MS);
                SSLParameters parametros = tls.getSSLParameters();
                parametros.setEndpointIdentificationAlgorithm("HTTPS");
                tls.setSSLParameters(parametros);
                tls.startHandshake();

                esperar(entrada, 220);
                comando(salida, entrada, "EHLO localhost", 250);
                String credenciales = "\0" + usuario + "\0" + clave;
                String autenticacion = Base64.getEncoder().encodeToString(credenciales.getBytes(StandardCharsets.UTF_8));
                comando(salida, entrada, "AUTH PLAIN " + autenticacion, 235);
                comando(salida, entrada, "MAIL FROM:<" + usuario + ">", 250);
                comando(salida, entrada, "RCPT TO:<" + destinatario + ">", 250);
                comando(salida, entrada, "DATA", 354);

                String fecha = DateTimeFormatter.RFC_1123_DATE_TIME
                        .format(momento.atZone(ZoneId.of("America/Bogota")));
                salida.write("From: Naturalnet <" + usuario + ">\r\n"
                        + "To: <" + destinatario + ">\r\n"
                        + "Subject: Nuevo ingreso a Admin de Naturalnet\r\n"
                        + "Date: " + fecha + "\r\n"
                        + "\r\nSe inicio sesion en el panel de Naturalnet.\r\n"
                        + "Cuenta: " + cuenta + "\r\n"
                        + "Fecha y hora de Bogota: " + fecha + "\r\n.\r\n");
                salida.flush();
                esperar(entrada, 250);
            }
        }
    }

    private static void comando(BufferedWriter salida, BufferedReader entrada, String comando, int respuesta)
            throws IOException {
        salida.write(comando + "\r\n");
        salida.flush();
        esperar(entrada, respuesta);
    }

    private static void esperar(BufferedReader entrada, int esperado) throws IOException {
        String codigo = Integer.toString(esperado);
        for (int lineas = 0; lineas < 40; lineas++) {
            String respuesta = entrada.readLine();
            if (respuesta == null || !respuesta.startsWith(codigo)) {
                String estado = respuesta != null && respuesta.matches("[0-9]{3}.*") ? respuesta.substring(0, 3) : "sin respuesta";
                throw new IOException("Respuesta SMTP inesperada (" + estado + ").");
            }
            if (respuesta.length() == 3 || respuesta.charAt(3) == ' ') {
                return;
            }
            if (respuesta.charAt(3) != '-') {
                break;
            }
        }
        throw new IOException("Respuesta SMTP no válida.");
    }
}
