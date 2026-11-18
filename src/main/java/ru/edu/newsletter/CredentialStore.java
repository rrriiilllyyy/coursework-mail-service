package ru.edu.newsletter;

import javax.crypto.AEADBadTagException;
import javax.crypto.Cipher;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.PBEKeySpec;
import javax.crypto.spec.SecretKeySpec;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.GeneralSecurityException;
import java.security.SecureRandom;
import java.util.Arrays;

/** Сохраняет SMTP-настройки в файле, зашифрованном мастер-паролем. */
public final class CredentialStore {
    private static final byte[] FILE_MAGIC = "SMCRED01".getBytes(StandardCharsets.US_ASCII);
    private static final int SALT_LENGTH = 16;
    private static final int IV_LENGTH = 12;
    private static final int KEY_LENGTH = 256;
    private static final int ITERATIONS = 210_000;
    private static final int TAG_LENGTH = 128;

    private CredentialStore() {
    }

    public static void save(Path file, MailConfig config, char[] masterPassword)
            throws IOException, GeneralSecurityException {
        byte[] salt = randomBytes(SALT_LENGTH);
        byte[] iv = randomBytes(IV_LENGTH);
        byte[] plainText = serialize(config);
        byte[] encrypted = crypt(Cipher.ENCRYPT_MODE, plainText, masterPassword, salt, iv);

        try {
            Path parent = file.toAbsolutePath().getParent();
            if (parent != null) {
                Files.createDirectories(parent);
            }
            try (DataOutputStream output = new DataOutputStream(Files.newOutputStream(file))) {
                output.write(FILE_MAGIC);
                output.write(salt);
                output.write(iv);
                output.write(encrypted);
            }
        } finally {
            Arrays.fill(plainText, (byte) 0);
            Arrays.fill(encrypted, (byte) 0);
        }
    }

    public static MailConfig load(Path file, char[] masterPassword)
            throws IOException, GeneralSecurityException {
        if (!Files.isRegularFile(file)) {
            throw new IOException("Файл зашифрованных настроек не найден: " + file);
        }

        byte[] salt;
        byte[] iv;
        byte[] encrypted;
        try (DataInputStream input = new DataInputStream(Files.newInputStream(file))) {
            byte[] magic = input.readNBytes(FILE_MAGIC.length);
            if (!Arrays.equals(magic, FILE_MAGIC)) {
                throw new IOException("Файл настроек имеет неизвестный формат");
            }
            salt = input.readNBytes(SALT_LENGTH);
            iv = input.readNBytes(IV_LENGTH);
            encrypted = input.readAllBytes();
        }

        if (salt.length != SALT_LENGTH || iv.length != IV_LENGTH || encrypted.length < 16) {
            throw new IOException("Файл зашифрованных настроек повреждён");
        }

        byte[] plainText;
        try {
            plainText = crypt(Cipher.DECRYPT_MODE, encrypted, masterPassword, salt, iv);
        } catch (AEADBadTagException exception) {
            throw new GeneralSecurityException(
                    "Неверный мастер-пароль или файл настроек повреждён", exception);
        }

        try {
            return deserialize(plainText);
        } finally {
            Arrays.fill(plainText, (byte) 0);
            Arrays.fill(encrypted, (byte) 0);
        }
    }

    private static byte[] serialize(MailConfig config) throws IOException {
        ByteArrayOutputStream buffer = new ByteArrayOutputStream();
        try (DataOutputStream output = new DataOutputStream(buffer)) {
            output.writeUTF(config.getHost());
            output.writeInt(config.getPort());
            output.writeBoolean(config.isSsl());
            output.writeBoolean(config.isStartTls());
            output.writeUTF(config.getUsername());
            output.writeUTF(config.getPassword());
            output.writeUTF(config.getFrom());
            output.writeUTF(config.getSubject());
        }
        return buffer.toByteArray();
    }

    private static MailConfig deserialize(byte[] data) throws IOException {
        try (DataInputStream input = new DataInputStream(new ByteArrayInputStream(data))) {
            return new MailConfig(
                    input.readUTF(), input.readInt(), input.readBoolean(), input.readBoolean(),
                    input.readUTF(), input.readUTF(), input.readUTF(), input.readUTF());
        } catch (IllegalArgumentException exception) {
            throw new IOException("Сохранённые настройки имеют неверный формат", exception);
        }
    }

    private static byte[] crypt(int mode, byte[] data, char[] password, byte[] salt, byte[] iv)
            throws GeneralSecurityException {
        PBEKeySpec keySpec = new PBEKeySpec(password, salt, ITERATIONS, KEY_LENGTH);
        try {
            byte[] keyBytes = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
                    .generateSecret(keySpec).getEncoded();
            try {
                Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
                cipher.init(mode, new SecretKeySpec(keyBytes, "AES"),
                        new GCMParameterSpec(TAG_LENGTH, iv));
                return cipher.doFinal(data);
            } finally {
                Arrays.fill(keyBytes, (byte) 0);
            }
        } finally {
            keySpec.clearPassword();
        }
    }

    private static byte[] randomBytes(int length) {
        byte[] value = new byte[length];
        new SecureRandom().nextBytes(value);
        return value;
    }
}
