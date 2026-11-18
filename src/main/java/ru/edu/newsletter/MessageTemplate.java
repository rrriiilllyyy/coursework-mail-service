package ru.edu.newsletter;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

/** Загружает текст письма и подставляет имя конкретного получателя. */
public final class MessageTemplate {
    private static final String NAME_PLACEHOLDER = "{name}";

    private final String text;

    private MessageTemplate(String text) {
        this.text = text;
    }

    public static MessageTemplate read(Path file) throws IOException {
        if (!Files.isRegularFile(file)) {
            throw new IOException("Не найден файл с текстом письма: " + file);
        }

        String text = Files.readString(file, StandardCharsets.UTF_8).trim();
        if (text.isEmpty()) {
            throw new IOException("Файл с текстом письма пустой");
        }
        if (!text.contains(NAME_PLACEHOLDER)) {
            throw new IOException("В тексте письма отсутствует подстановка {name}");
        }

        return new MessageTemplate(text);
    }

    public String render(String recipientName) {
        return text.replace(NAME_PLACEHOLDER, recipientName);
    }
}
