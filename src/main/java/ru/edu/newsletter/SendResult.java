package ru.edu.newsletter;

import java.util.List;

/** Итог отправки писем: число успешных отправок и список ошибок. */
public final class SendResult {
    private final int sentCount;
    private final List<String> errors;

    public SendResult(int sentCount, List<String> errors) {
        this.sentCount = sentCount;
        this.errors = List.copyOf(errors);
    }

    public int getSentCount() {
        return sentCount;
    }

    public List<String> getErrors() {
        return errors;
    }

    public int getFailedCount() {
        return errors.size();
    }
}
