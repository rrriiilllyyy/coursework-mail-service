package ru.edu.newsletter;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/** Читает имена и адреса получателей из CSV-файла. */
public final class RecipientReader {
    private RecipientReader() {
    }

    public static RecipientLoadResult read(Path file) throws IOException {
        if (!Files.isRegularFile(file)) {
            throw new IOException("Не найден файл со списком получателей: " + file);
        }

        List<Recipient> recipients = new ArrayList<>();
        List<String> warnings = new ArrayList<>();
        Set<String> uniqueEmails = new HashSet<>();
        List<String> lines = Files.readAllLines(file, StandardCharsets.UTF_8);
        for (int i = 0; i < lines.size(); i++) {
            readLine(lines.get(i), i + 1, recipients, warnings, uniqueEmails);
        }
        return new RecipientLoadResult(recipients, warnings);
    }

    private static void readLine(String source, int lineNumber, List<Recipient> recipients,
                                 List<String> warnings, Set<String> uniqueEmails) {
        String line = source.replace("\\uFEFF", "").trim();
        if (isIgnorable(line)) {
            return;
        }

        String[] fields = line.split(";", 2);
        if (isHeader(fields)) {
            return;
        }
        if (fields.length != 2) {
            warnings.add("Строка " + lineNumber + ": ожидается формат Имя;email@example.com");
            return;
        }
        addRecipient(fields, lineNumber, recipients, warnings, uniqueEmails);
    }

    private static void addRecipient(String[] fields, int lineNumber,
                                     List<Recipient> recipients, List<String> warnings,
                                     Set<String> uniqueEmails) {
        String name = fields[0].trim();
        String email = fields[1].trim();
        if (name.isEmpty() || !EmailValidator.isValid(email)) {
            warnings.add("Строка " + lineNumber + ": пустое имя или некорректный email");
            return;
        }
        if (!uniqueEmails.add(email.toLowerCase(Locale.ROOT))) {
            warnings.add("Строка " + lineNumber + ": адрес " + email + " уже есть в списке");
            return;
        }
        recipients.add(new Recipient(name, email));
    }

    private static boolean isIgnorable(String line) {
        return line.isEmpty() || line.startsWith("#");
    }

    private static boolean isHeader(String[] fields) {
        return fields.length == 2
                && fields[0].trim().equalsIgnoreCase("name")
                && fields[1].trim().equalsIgnoreCase("email");
    }
}
