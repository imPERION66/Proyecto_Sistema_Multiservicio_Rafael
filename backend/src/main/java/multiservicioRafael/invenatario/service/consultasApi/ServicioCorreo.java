package multiservicioRafael.invenatario.service.consultasApi;

import java.util.Properties;
import javax.mail.Message;
import javax.mail.PasswordAuthentication;
import javax.mail.Session;
import javax.mail.Transport;
import javax.mail.internet.InternetAddress;
import javax.mail.internet.MimeMessage;
import multiservicioRafael.invenatario.service.Patrones.RegistroCodigosVerificacion;

public class ServicioCorreo {

    private static ServicioCorreo instancia;
    private final Properties config;

    private ServicioCorreo() {
        config = cargarConfiguracion();
    }

    public static synchronized ServicioCorreo getInstancia() {
        if (instancia == null) {
            instancia = new ServicioCorreo();
        }
        return instancia;
    }

    public boolean enviarCodigoVerificacion(String correoDestino, String codigo) {
        int minutos = RegistroCodigosVerificacion.getInstancia().getMinutosValidez();

        String html = """
            <div style="max-width:600px;margin:auto;padding:35px;background:#ffffff;border:1px solid #dddddd;border-radius:12px;font-family:Arial,sans-serif;">
                <h1 style="text-align:center;color:#1565C0;">🔐 Multiservicio Rafael</h1>
                <p>Hola,</p>
                <p>Usa el siguiente código para verificar tu cuenta:</p>
                <div style="background:#F3F6FF;padding:20px;text-align:center;border-radius:10px;">
                    <span style="font-size:34px;font-weight:bold;color:#1565C0;letter-spacing:6px;">%s</span>
                </div>
                <p>Este código es válido por <strong>%d minutos</strong>.</p>
                <p>Si no realizaste esta solicitud, ignora este mensaje.</p>
                <hr>
                <p style="color:#777">Gracias por confiar en nosotros.<br>Equipo Multiservicio Rafael</p>
            </div>
            """.formatted(codigo, minutos);

        return enviarCorreoHtml(correoDestino, "🔐 Código de verificación - Multiservicios Rafael", html);
    }

    public boolean enviarCorreoCorporativoTrabajador(
            String correoDestino,
            String nombreTrabajador,
            String asunto,
            String mensaje,
            String nombreRemitente) {

        String saludoNombre = (nombreTrabajador != null && !nombreTrabajador.isBlank())
                ? escaparHtml(nombreTrabajador.trim())
                : "estimado(a) colaborador(a)";

        String asuntoLimpio = (asunto != null && !asunto.isBlank())
                ? asunto.trim()
                : "Comunicado de Administración";

        String asuntoFinal = asuntoLimpio.toLowerCase().contains("multiservicio")
                ? "📩 " + asuntoLimpio
                : "📩 " + asuntoLimpio + " - Multiservicios Rafael";

        String mensajeFormateado = escaparHtml(mensaje != null ? mensaje.trim() : "")
                .replace("\r\n", "<br>")
                .replace("\n", "<br>");

        String firmadoPor = (nombreRemitente != null && !nombreRemitente.isBlank())
                ? escaparHtml(nombreRemitente.trim())
                : "Administración";

        String html = """
            <div style="max-width:600px;margin:auto;padding:32px;background:#ffffff;border:1px solid #e0e0e0;border-radius:12px;font-family:Arial,Helvetica,sans-serif;color:#222222;">
                <div style="text-align:center;padding-bottom:18px;border-bottom:2px solid #851d1d;">
                    <h1 style="margin:0;color:#851d1d;font-size:26px;">🛠️ Multiservicio Rafael</h1>
                    <p style="margin:6px 0 0;color:#666666;font-size:13px;letter-spacing:0.5px;">COMUNICADO INTERNO</p>
                </div>
                <p style="margin-top:24px;font-size:15px;">Hola <strong>%s</strong>,</p>
                <p style="font-size:14px;color:#444444;margin-bottom:16px;">Tienes el siguiente mensaje de parte de <strong>%s</strong>:</p>
                <div style="background:#f8f9fb;border-left:4px solid #dc3545;padding:18px 20px;border-radius:8px;font-size:15px;line-height:1.6;color:#1f2937;">
                    %s
                </div>
                <p style="margin-top:22px;font-size:13px;color:#666666;">
                    Por favor, atiende este comunicado a la brevedad posible.
                </p>
                <hr style="border:none;border-top:1px solid #e5e7eb;margin:24px 0 16px;">
                <p style="color:#777777;font-size:12px;margin:0;line-height:1.5;">
                    Enviado desde el Sistema de Gestión.<br>
                    <strong>Equipo Multiservicio Rafael</strong>
                </p>
            </div>
            """.formatted(saludoNombre, firmadoPor, mensajeFormateado);

        return enviarCorreoHtml(correoDestino, asuntoFinal, html);
    }

    private boolean enviarCorreoHtml(String correoDestino, String asunto, String html) {
        String remitente = config.getProperty("brevo.smtp.from", "cruzvasquezyhomar@gmail.com");
        String user = config.getProperty("brevo.smtp.user", "bb0ac3001@smtp-brevo.com");
        String pass = config.getProperty("brevo.smtp.password", System.getenv().getOrDefault("BREVO_SMTP_PASSWORD", ""));
        String host = config.getProperty("brevo.smtp.host", "smtp-relay.brevo.com");

        String[] portsToTry = {"587", "2525", "465"};
        for (String port : portsToTry) {
            try {
                System.out.println("Intentando enviar correo a " + correoDestino + " por puerto " + port + "...");
                Properties props = new Properties();
                props.put("mail.smtp.auth", "true");
                props.put("mail.smtp.host", host);
                props.put("mail.smtp.port", port);
                props.put("mail.smtp.connectiontimeout", "8000");
                props.put("mail.smtp.timeout", "8000");
                props.put("mail.smtp.ssl.protocols", "TLSv1.2 TLSv1.3");
                props.put("mail.smtp.ssl.trust", "*");

                if ("465".equals(port)) {
                    props.put("mail.smtp.ssl.enable", "true");
                    props.put("mail.smtp.socketFactory.port", "465");
                    props.put("mail.smtp.socketFactory.class", "javax.net.ssl.SSLSocketFactory");
                } else {
                    props.put("mail.smtp.starttls.enable", "true");
                    props.put("mail.smtp.starttls.required", "true");
                }

                Session session = Session.getInstance(props, new javax.mail.Authenticator() {
                    @Override
                    protected PasswordAuthentication getPasswordAuthentication() {
                        return new PasswordAuthentication(user, pass);
                    }
                });

                Message message = new MimeMessage(session);
                message.setFrom(new InternetAddress(remitente, "Multiservicios Rafael"));
                message.setRecipients(Message.RecipientType.TO, InternetAddress.parse(correoDestino));
                message.setSubject(asunto);
                message.setContent(html, "text/html; charset=utf-8");

                Transport.send(message);
                System.out.println("Correo enviado exitosamente vía puerto " + port);
                return true;
            } catch (Exception e) {
                System.err.println("Fallo envío por puerto " + port + ": " + e.getMessage());
            }
        }
        return false;
    }

    private String escaparHtml(String texto) {
        if (texto == null) return "";
        return texto
                .replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;")
                .replace("'", "&#39;");
    }

    private Properties cargarConfiguracion() {
        return multiservicioRafael.invenatario.config.EnvLoader.loadProperties();
    }
}