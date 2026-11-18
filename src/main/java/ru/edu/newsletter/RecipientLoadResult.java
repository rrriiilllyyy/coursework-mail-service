package ru.edu.newsletter;

import java.util.List;

/** Содержит загруженных получателей и предупреждения о пропущенных строках. */
public final class RecipientLoadResult {
    private final List<Recipient> recipients;
    private final List<String> warnings;

    public RecipientLoadResult(List<Recipient> recipients, List<String> warnings) {
        this.recipients = List.copyOf(recipients);
        this.warnings = List.copyOf(warnings);
    }

    public List<Recipient> getRecipients() {
        return recipients;
    }

    public List<String> getWarnings() {
        return warnings;
    }
}
