package ru.edu.newsletter;

import javax.swing.JPasswordField;
import javax.swing.JOptionPane;
import java.awt.GraphicsEnvironment;
import java.io.Console;
import java.io.IOException;
import java.util.Arrays;

/** Запрашивает секретные данные, не отображая введённые символы. */
public final class PasswordPrompt {
    private PasswordPrompt() {
    }

    public static char[] readSecret(String prompt) throws IOException {
        Console console = System.console();
        if (console != null) {
            char[] value = console.readPassword("%s", prompt);
            return validate(value);
        }
        if (!GraphicsEnvironment.isHeadless()) {
            return readFromDialog(prompt);
        }
        throw new IOException("Невозможно безопасно запросить пароль. Запустите программу "
                + "в терминале или в IntelliJ IDEA с графическим интерфейсом.");
    }

    private static char[] readFromDialog(String prompt) throws IOException {
        JPasswordField field = new JPasswordField(24);
        int result = JOptionPane.showConfirmDialog(null, field, prompt,
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.QUESTION_MESSAGE);
        if (result != JOptionPane.OK_OPTION) {
            throw new IOException("Ввод отменён пользователем");
        }
        char[] value = field.getPassword();
        field.setText("");
        return validate(value);
    }

    private static char[] validate(char[] value) throws IOException {
        if (value == null || value.length == 0) {
            if (value != null) {
                Arrays.fill(value, '\0');
            }
            throw new IOException("Пустое значение не допускается");
        }
        return value;
    }
}
