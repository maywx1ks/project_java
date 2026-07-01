package com.enterprise.alert;


import com.enterprise.config.AppConfig;

import javax.net.ssl.SSLSocket;
import javax.net.ssl.SSLSocketFactory;
import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Base64;

/**
 * Prosty klient SMTP uzywany przez kanal alertow EMAIL.
 *
 * <p>Klient czyta wartosci domyslne z {@code application.properties}. Zmienne
 * srodowiskowe Windows moga je nadpisac, gdy chcemy uzyc prawdziwego konta mailowego.</p>
 */
public class SmtpEmailSender {
    private final String host;
    private final int port;
    private final String username;
    private final String password;
    private final String from;
    private final boolean ssl;
    private final boolean startTls;

    public SmtpEmailSender(String host, int port, String username, String password,
                           String from, boolean ssl, boolean startTls) {
        this.host = host;
        this.port = port;
        this.username = username;
        this.password = password;
        this.from = from;
        this.ssl = ssl;
        this.startTls = startTls;
    }

    public static SmtpEmailSender createDefault() {
        String host = AppConfig.get("watchdog.smtp.host", "WATCHDOG_SMTP_HOST", "");
        int port = AppConfig.getInt("watchdog.smtp.port", "WATCHDOG_SMTP_PORT", 587);
        String username = valueOrEmpty(AppConfig.get("watchdog.smtp.user", "WATCHDOG_SMTP_USER", ""));
        String password = valueOrEmpty(AppConfig.get("watchdog.smtp.password", "WATCHDOG_SMTP_PASSWORD", ""));
        String from = valueOrEmpty(AppConfig.get("watchdog.smtp.from", "WATCHDOG_SMTP_FROM", ""));
        if (from.isEmpty()) {
            from = username;
        }
        boolean ssl = AppConfig.getBoolean("watchdog.smtp.ssl", "WATCHDOG_SMTP_SSL", port == 465);
        boolean startTls = AppConfig.getBoolean("watchdog.smtp.starttls", "WATCHDOG_SMTP_STARTTLS", port == 587);
        return new SmtpEmailSender(valueOrEmpty(host), port, username, password, from, ssl, startTls);
    }

    public boolean isConfigured() {
        return !host.isEmpty() && port > 0 && !from.isEmpty();
    }

    public void send(String to, String subject, String body) throws IOException {
        if (!isConfigured()) {
            throw new IOException("SMTP is not configured. Set WATCHDOG_SMTP_HOST, WATCHDOG_SMTP_FROM, and optional auth variables.");
        }
        if (to == null || to.trim().isEmpty()) {
            throw new IOException("Email destination is empty.");
        }

        Socket socket = openSocket();
        SmtpSession session = new SmtpSession(socket);
        try {
            session.expect(220);
            session.command("EHLO enterprise-watchdog", 250);
            if (startTls && !ssl) {
                session.command("STARTTLS", 220);
                socket = ((SSLSocketFactory) SSLSocketFactory.getDefault()).createSocket(
                        socket, host, port, true);
                ((SSLSocket) socket).startHandshake();
                session = new SmtpSession(socket);
                session.command("EHLO enterprise-watchdog", 250);
            }
            if (!username.isEmpty()) {
                session.command("AUTH LOGIN", 334);
                session.command(base64(username), 334);
                session.command(base64(password), 235);
            }
            session.command("MAIL FROM:<" + from + ">", 250);
            session.command("RCPT TO:<" + to.trim() + ">", 250, 251);
            session.command("DATA", 354);
            session.writeData(buildMessage(to.trim(), subject, body));
            session.expect(250);
            session.command("QUIT", 221);
        } finally {
            socket.close();
        }
    }

    private Socket openSocket() throws IOException {
        if (ssl) {
            SSLSocket socket = (SSLSocket) SSLSocketFactory.getDefault().createSocket(host, port);
            socket.startHandshake();
            return socket;
        }
        return new Socket(host, port);
    }

    private String buildMessage(String to, String subject, String body) {
        String safeBody = body == null ? "" : body;
        StringBuilder message = new StringBuilder();
        message.append("From: ").append(from).append("\r\n");
        message.append("To: ").append(to).append("\r\n");
        message.append("Subject: ").append(subject == null ? "Enterprise Watchdog alert" : subject).append("\r\n");
        message.append("Date: ").append(DateTimeFormatter.RFC_1123_DATE_TIME.format(ZonedDateTime.now())).append("\r\n");
        message.append("Content-Type: text/plain; charset=UTF-8\r\n");
        message.append("\r\n");
        for (String line : safeBody.replace("\r\n", "\n").split("\n", -1)) {
            if (line.startsWith(".")) {
                message.append(".");
            }
            message.append(line).append("\r\n");
        }
        message.append(".\r\n");
        return message.toString();
    }

    private static String valueOrEmpty(String value) {
        return value == null ? "" : value.trim();
    }

    private static String base64(String value) {
        return Base64.getEncoder().encodeToString(value.getBytes(StandardCharsets.UTF_8));
    }

    private static class SmtpSession {
        private final BufferedReader reader;
        private final BufferedWriter writer;

        SmtpSession(Socket socket) throws IOException {
            this.reader = new BufferedReader(new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8));
            this.writer = new BufferedWriter(new OutputStreamWriter(socket.getOutputStream(), StandardCharsets.UTF_8));
        }

        void command(String command, int... expectedCodes) throws IOException {
            writer.write(command);
            writer.write("\r\n");
            writer.flush();
            expect(expectedCodes);
        }

        void writeData(String data) throws IOException {
            writer.write(data);
            writer.flush();
        }

        void expect(int... expectedCodes) throws IOException {
            SmtpResponse response = readResponse();
            for (int expectedCode : expectedCodes) {
                if (response.code == expectedCode) {
                    return;
                }
            }
            throw new IOException("SMTP error " + response.code + ": " + response.text);
        }

        private SmtpResponse readResponse() throws IOException {
            StringBuilder text = new StringBuilder();
            String line = reader.readLine();
            if (line == null || line.length() < 3) {
                throw new IOException("SMTP server closed the connection.");
            }
            int code = Integer.parseInt(line.substring(0, 3));
            text.append(line);
            while (line.length() > 3 && line.charAt(3) == '-') {
                line = reader.readLine();
                if (line == null) {
                    break;
                }
                text.append('\n').append(line);
            }
            return new SmtpResponse(code, text.toString());
        }
    }

    private static class SmtpResponse {
        private final int code;
        private final String text;

        SmtpResponse(int code, String text) {
            this.code = code;
            this.text = text;
        }
    }
}

