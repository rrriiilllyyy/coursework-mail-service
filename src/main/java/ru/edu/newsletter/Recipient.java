package ru.edu.newsletter;

/** Данные одного получателя рассылки. */
public final class Recipient {
    private final String name;
    private final String email;

    public Recipient(String name, String email) {
        this.name = name;
        this.email = email;
    }

    public String getName() {
        return name;
    }

    public String getEmail() {
        return email;
    }
}
