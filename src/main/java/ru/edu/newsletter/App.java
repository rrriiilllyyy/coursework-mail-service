package ru.edu.newsletter;

import javax.mail.MessagingException;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.GeneralSecurityException;
import java.util.Arrays;
import java.util.List;

/** Точка входа консольного приложения для персонализированной почтовой рассылки. */
public final class App {
    private static final BufferedReader INPUT = new BufferedReader(
            new InputStreamReader(System.in, StandardCharsets.UTF_8));
    private static final int PREVIEW_LIMIT = 5;

    private App() {
    }

    public static void main(String[] args) {
        try {
            start(args);
        } catch (IOException | GeneralSecurityException | IllegalArgumentException exception) {
            System.err.println("Ошибка: " + exception.getMessage());
        }
    }

    private static void start(String[] args)
            throws IOException, GeneralSecurityException {
        Path credentialsPath = pathArgument(args, 0, "data/credentials.enc");
        Path recipientsPath = pathArgument(args, 1, "data/recipients.csv");
        Path messagePath = pathArgument(args, 2, "data/message.txt");
        RecipientLoadResult loaded = RecipientReader.read(recipientsPath);
        MessageTemplate template = MessageTemplate.read(messagePath);
        List<Recipient> recipients = loaded.getRecipients();

        printWarnings(loaded.getWarnings());
        if (recipients.isEmpty()) {
            throw new IOException("В файле не найдено ни одного корректного получателя: "
                    + recipientsPath);
        }

        System.out.println("Загружено получателей: " + recipients.size());
        runMenu(credentialsPath, recipients, template);
    }

    private static void runMenu(Path credentialsPath, List<Recipient> recipients,
                                MessageTemplate template)
            throws IOException, GeneralSecurityException {
        while (true) {
            System.out.println();
            System.out.println("=== Сервисная почтовая рассылка ===");
            System.out.println("1 - настроить или изменить почтовый аккаунт");
            System.out.println("2 - тестовый просмотр писем без отправки");
            System.out.println("3 - отправить письма получателям");
            System.out.println("0 - выход");
            String choice = readLine("Ваш выбор: ");

            if (choice == null || choice.trim().equals("0")) {
                return;
            }
            switch (choice.trim()) {
                case "1":
                    setupCredentials(credentialsPath);
                    break;
                case "2":
                    printPreview(recipients, template);
                    break;
                case "3":
                    sendMessages(credentialsPath, recipients, template);
                    break;
                default:
                    System.out.println("Неизвестная команда. Введите 0, 1, 2 или 3.");
            }
        }
    }

    private static void setupCredentials(Path file)
            throws IOException, GeneralSecurityException {
        MailConfig config = readMailConfig();
        char[] masterPassword = readNewMasterPassword();
        try {
            CredentialStore.save(file, config, masterPassword);
            System.out.println("Настройки сохранены в зашифрованном виде: " + file);
            System.out.println("Мастер-пароль не сохраняется. Не забудьте его.");
        } finally {
            Arrays.fill(masterPassword, '\0');
        }
    }

    private static MailConfig readMailConfig() throws IOException {
        SmtpSettings smtp = readSmtpSettings();
        String username = readRequired("Логин SMTP: ");
        char[] appPassword = PasswordPrompt.readSecret("Введите пароль приложения почты");
        String password = new String(appPassword);
        Arrays.fill(appPassword, '\0');
        String from = readRequired("Email отправителя: ");
        String subject = readRequired("Тема письма: ");
        return new MailConfig(smtp.getHost(), smtp.getPort(), smtp.isSsl(), smtp.isStartTls(),
                username, password, from, subject);
    }

    private static SmtpSettings readSmtpSettings() throws IOException {
        System.out.println();
        System.out.println("Выберите почтовый сервис:");
        System.out.println("1 - Яндекс Почта (SSL, порт 465)");
        System.out.println("2 - Gmail (SSL, порт 465)");
        System.out.println("3 - другой SMTP-сервер");
        String provider = readRequired("Ваш выбор: ");

        switch (provider) {
            case "1":
                return new SmtpSettings("smtp.yandex.ru", 465, true, false);
            case "2":
                return new SmtpSettings("smtp.gmail.com", 465, true, false);
            case "3":
                return readCustomSmtpSettings();
            default:
                throw new IOException("Неизвестный почтовый сервис");
        }
    }

    private static SmtpSettings readCustomSmtpSettings() throws IOException {
        String host = readRequired("Адрес SMTP-сервера: ");
        int port = readPort();
        boolean ssl = readSecurityMode().equals("1");
        return new SmtpSettings(host, port, ssl, !ssl);
    }

    private static char[] readNewMasterPassword() throws IOException {
        char[] first = PasswordPrompt.readSecret("Создайте мастер-пароль (не менее 8 символов)");
        if (first.length < 8) {
            Arrays.fill(first, '\0');
            throw new IOException("Мастер-пароль должен содержать не менее 8 символов");
        }

        char[] second = PasswordPrompt.readSecret("Повторите мастер-пароль");
        if (!Arrays.equals(first, second)) {
            Arrays.fill(first, '\0');
            Arrays.fill(second, '\0');
            throw new IOException("Мастер-пароли не совпадают");
        }
        Arrays.fill(second, '\0');
        return first;
    }

    private static void sendMessages(Path credentialsPath, List<Recipient> recipients,
                                     MessageTemplate template)
            throws IOException, GeneralSecurityException {
        if (!Files.isRegularFile(credentialsPath)) {
            System.out.println("Почтовый аккаунт ещё не настроен. Сначала выберите пункт 1.");
            return;
        }

        char[] masterPassword = PasswordPrompt.readSecret("Введите мастер-пароль для расшифровки настроек");
        try {
            MailConfig config = CredentialStore.load(credentialsPath, masterPassword);
            if (!confirmSending(recipients.size())) {
                System.out.println("Отправка отменена.");
                return;
            }
            sendAll(recipients, template, config);
        } finally {
            Arrays.fill(masterPassword, '\0');
        }
    }

    private static void sendAll(List<Recipient> recipients, MessageTemplate template,
                                MailConfig config) {
        try {
            SendResult result = new MailSender(config).sendAll(recipients, template);
            printSendResult(result);
        } catch (MessagingException exception) {
            System.err.println("Не удалось подключиться к SMTP-серверу или выполнить авторизацию.");
            System.err.println("Проверьте настройки сервера и пароль приложения.");
            System.err.println("Подробности: " + exception.getMessage());
        }
    }

    private static void printPreview(List<Recipient> recipients, MessageTemplate template) {
        int previewCount = Math.min(recipients.size(), PREVIEW_LIMIT);
        for (int i = 0; i < previewCount; i++) {
            Recipient recipient = recipients.get(i);
            System.out.println();
            System.out.println("Письмо " + (i + 1) + ". Получатель: " + recipient.getEmail());
            System.out.println("----------------------------------------");
            System.out.println(template.render(recipient.getName()));
            System.out.println("----------------------------------------");
        }
        if (recipients.size() > PREVIEW_LIMIT) {
            System.out.println("Остальные письма не показаны (всего " + recipients.size() + ").");
        }
        System.out.println("Тестовый режим завершён. Письма не отправлялись.");
    }

    private static boolean confirmSending(int count) throws IOException {
        System.out.println("Будет отправлено писем: " + count);
        return "SEND".equalsIgnoreCase(readRequired("Для подтверждения введите SEND: "));
    }

    private static void printWarnings(List<String> warnings) {
        for (String warning : warnings) {
            System.out.println("Предупреждение: " + warning);
        }
    }

    private static void printSendResult(SendResult result) {
        System.out.println();
        System.out.println("Рассылка завершена.");
        System.out.println("Успешно отправлено: " + result.getSentCount());
        System.out.println("Не отправлено: " + result.getFailedCount());
        for (String error : result.getErrors()) {
            System.out.println("  " + error);
        }
    }

    private static int readPort() throws IOException {
        try {
            int port = Integer.parseInt(readRequired("Порт SMTP: "));
            if (port < 1 || port > 65535) {
                throw new NumberFormatException();
            }
            return port;
        } catch (NumberFormatException exception) {
            throw new IOException("Порт должен быть числом от 1 до 65535");
        }
    }

    private static String readSecurityMode() throws IOException {
        System.out.println("Защита соединения: 1 - SSL, 2 - STARTTLS");
        String mode = readRequired("Ваш выбор: ");
        if (!mode.equals("1") && !mode.equals("2")) {
            throw new IOException("Необходимо выбрать SSL или STARTTLS");
        }
        return mode;
    }

    private static String readRequired(String prompt) throws IOException {
        String value = readLine(prompt);
        if (value == null || value.isBlank()) {
            throw new IOException("Ввод не может быть пустым");
        }
        return value.trim();
    }

    private static String readLine(String prompt) throws IOException {
        System.out.print(prompt);
        return INPUT.readLine();
    }

    private static Path pathArgument(String[] args, int index, String defaultPath) {
        return Path.of(args.length > index ? args[index] : defaultPath);
    }
}
