package ru.edu.newsletter;

/** Содержит адрес SMTP-сервера, порт и способ защиты соединения. */
public final class SmtpSettings {
    private final String host;
    private final int port;
    private final boolean ssl;
    private final boolean startTls;

    public SmtpSettings(String host, int port, boolean ssl, boolean startTls) {
        this.host = host;
        this.port = port;
        this.ssl = ssl;
        this.startTls = startTls;
    }

    public String getHost() {
        return host;
    }

    public int getPort() {
        return port;
    }

    public boolean isSsl() {
        return ssl;
    }

    public boolean isStartTls() {
        return startTls;
    }
}
