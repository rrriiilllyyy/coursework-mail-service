package ru.edu.newsletter;

import javax.mail.internet.AddressException;
import javax.mail.internet.InternetAddress;

/** Проверяет корректность адреса электронной почты. */
public final class EmailValidator {
    private EmailValidator() {
    }

    public static boolean isValid(String email) {
        try {
            InternetAddress address = new InternetAddress(email, true);
            address.validate();
            return email.equals(address.getAddress());
        } catch (AddressException exception) {
            return false;
        }
    }
}
