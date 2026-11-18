package ru.edu.newsletter;

/** Хранит SMTP-настройки и данные учётной записи отправителя. */
public final class MailConfig {
    private final String host;
    private final int port;
    private final boolean ssl;
    private final boolean startTls;
    private final String username;
    private final String password;
    private final String from;
    private final String subject;

    public MailConfig(String host, int port, boolean ssl, boolean startTls,
                      String username, String password, String from, String subject) {
        this.host = requireText(host, "SMTP-сервер");
        this.port = validatePort(port);
        if (ssl == startTls) {
            throw new IllegalArgumentException("Выберите один режим защиты: SSL или STARTTLS");
        }
        this.ssl = ssl;
        this.startTls = startTls;
        this.username = requireText(username, "Логин SMTP");
        this.password = requireText(password, "Пароль приложения");
        this.from = requireText(from, "Адрес отправителя");
        if (!EmailValidator.isValid(from)) {
            throw new IllegalArgumentException("Некорректный адрес отправителя");
        }
        this.subject = requireText(subject, "Тема письма");
    }

    private static String requireText(String value, String field) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(field + " не может быть пустым");
        }
        return value.trim();
    }

    private static int validatePort(int port) {
        if (port < 1 || port > 65535) {
            throw new IllegalArgumentException("Порт SMTP должен быть от 1 до 65535");
        }
        return port;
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

    public String getUsername() {
        return username;
    }

    public String getPassword() {
        return password;
    }

    public String getFrom() {
        return from;
    }

    public String getSubject() {
        return subject;
    }
}
