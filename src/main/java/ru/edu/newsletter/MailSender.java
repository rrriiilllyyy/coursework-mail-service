package ru.edu.newsletter;

import javax.mail.Message;
import javax.mail.MessagingException;
import javax.mail.Session;
import javax.mail.Transport;
import javax.mail.internet.InternetAddress;
import javax.mail.internet.MimeMessage;
import java.util.ArrayList;
import java.util.List;
import java.util.Properties;

/** Отправляет каждому получателю отдельное персонализированное письмо через SMTP. */
public final class MailSender {
    private final MailConfig config;
    private final Session session;

    public MailSender(MailConfig config) {
        this.config = config;
        this.session = createSession(config);
    }

    private Session createSession(MailConfig mailConfig) {
        Properties properties = new Properties();
        properties.put("mail.smtp.host", mailConfig.getHost());
        properties.put("mail.smtp.port", String.valueOf(mailConfig.getPort()));
        properties.put("mail.smtp.auth", "true");
        properties.put("mail.smtp.ssl.enable", String.valueOf(mailConfig.isSsl()));
        properties.put("mail.smtp.starttls.enable", String.valueOf(mailConfig.isStartTls()));
        properties.put("mail.smtp.starttls.required", String.valueOf(mailConfig.isStartTls()));
        properties.put("mail.smtp.connectiontimeout", "10000");
        properties.put("mail.smtp.timeout", "10000");
        properties.put("mail.smtp.writetimeout", "10000");
        return Session.getInstance(properties);
    }

    public SendResult sendAll(List<Recipient> recipients, MessageTemplate template)
            throws MessagingException {
        List<String> errors = new ArrayList<>();
        int sentCount = 0;
        Transport transport = session.getTransport("smtp");

        try {
            transport.connect(config.getHost(), config.getPort(),
                    config.getUsername(), config.getPassword());
            for (Recipient recipient : recipients) {
                try {
                    if (!transport.isConnected()) {
                        transport.connect(config.getHost(), config.getPort(),
                                config.getUsername(), config.getPassword());
                    }
                    sendOne(transport, recipient, template.render(recipient.getName()));
                    sentCount++;
                    System.out.println("Отправлено: " + recipient.getEmail());
                } catch (MessagingException exception) {
                    errors.add(recipient.getEmail() + " — " + safeMessage(exception));
                    System.err.println("Ошибка отправки: " + recipient.getEmail());
                }
            }
        } finally {
            closeConnection(transport);
        }
        return new SendResult(sentCount, errors);
    }

    private void sendOne(Transport transport, Recipient recipient, String text)
            throws MessagingException {
        MimeMessage message = new MimeMessage(session);
        message.setFrom(new InternetAddress(config.getFrom()));
        message.setRecipient(Message.RecipientType.TO, new InternetAddress(recipient.getEmail()));
        message.setSubject(config.getSubject(), "UTF-8");
        message.setText(text, "UTF-8");
        transport.sendMessage(message, message.getAllRecipients());
    }

    private void closeConnection(Transport transport) {
        if (transport.isConnected()) {
            try {
                transport.close();
            } catch (MessagingException exception) {
                System.err.println("Предупреждение: SMTP-соединение не удалось закрыть корректно.");
            }
        }
    }

    private String safeMessage(MessagingException exception) {
        String message = exception.getMessage();
        return message == null || message.isBlank() ? "неизвестная ошибка SMTP" : message;
    }
}
