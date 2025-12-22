package com.mycompany.rtsstand.optimizer;

import com.mycompany.rtsstand.balance.ir.ParameterVector;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Comparator;
import java.util.Map;
import java.util.TreeMap;

/**
 * Стабильный sha256 для ParameterVector (ключи сортируются, числа сериализуются как Double.toString()).
 */
public final class ParameterVectorHasher {

    private ParameterVectorHasher() {
    }

    public static String sha256(ParameterVector vector) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            String canonical = canonicalString(vector);
            byte[] digest = md.digest(canonical.getBytes(StandardCharsets.UTF_8));
            return toHex(digest);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 недоступен", e);
        }
    }

    private static String canonicalString(ParameterVector vector) {
        Map<String, Double> values = vector != null ? vector.values() : null;
        if (values == null) return "";

        TreeMap<String, Double> sorted = new TreeMap<>(Comparator.naturalOrder());
        sorted.putAll(values);

        StringBuilder sb = new StringBuilder(sorted.size() * 32);
        for (Map.Entry<String, Double> e : sorted.entrySet()) {
            String k = e.getKey();
            Double v = e.getValue();
            if (k == null || v == null) continue;
            sb.append(k).append('=').append(Double.toString(v)).append('\n');
        }
        return sb.toString();
    }

    private static String toHex(byte[] bytes) {
        StringBuilder sb = new StringBuilder(bytes.length * 2);
        for (byte b : bytes) {
            sb.append(Character.forDigit((b >>> 4) & 0xF, 16));
            sb.append(Character.forDigit(b & 0xF, 16));
        }
        return sb.toString();
    }
}


