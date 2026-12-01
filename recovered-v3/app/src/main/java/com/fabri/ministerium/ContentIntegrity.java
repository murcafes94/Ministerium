package com.fabri.ministerium;
import java.io.*;
import java.security.MessageDigest;
import java.util.Locale;

public final class ContentIntegrity {
    private ContentIntegrity() {}
    public static String sha256(File file) throws Exception {
        MessageDigest digest = MessageDigest.getInstance("SHA-256");
        try (InputStream input = new FileInputStream(file)) {
            byte[] buffer = new byte[8192];
            int count;
            while ((count = input.read(buffer)) != -1) digest.update(buffer, 0, count);
        }
        StringBuilder result = new StringBuilder(64);
        for (byte value : digest.digest()) result.append(String.format(Locale.US, "%02x", value & 255));
        return result.toString();
    }
    public static boolean matches(File file, String expected) throws Exception {
        return expected != null && expected.matches("[a-fA-F0-9]{64}") && sha256(file).equalsIgnoreCase(expected);
    }
}
