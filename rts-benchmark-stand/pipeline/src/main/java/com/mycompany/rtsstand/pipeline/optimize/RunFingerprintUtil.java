package com.mycompany.rtsstand.pipeline.optimize;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Instant;
import java.util.HexFormat;
import java.util.Map;

final class RunFingerprintUtil {

    private static final ObjectMapper CANON = new ObjectMapper()
            .configure(SerializationFeature.ORDER_MAP_ENTRIES_BY_KEYS, true)
            .configure(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS, false);

    private RunFingerprintUtil() {
    }

    static Map<String, Object> computeFingerprint(Object config, String gitCommit, String engineVersion) {
        String configHash = sha256(canonicalJson(config));
        String combined = configHash
                + (gitCommit != null && !gitCommit.isBlank() ? "|git:" + gitCommit : "")
                + (engineVersion != null && !engineVersion.isBlank() ? "|engine:" + engineVersion : "");
        String runHash = sha256(combined);
        
        // Map.of() не принимает null, используем HashMap
        java.util.Map<String, Object> fingerprint = new java.util.LinkedHashMap<>();
        fingerprint.put("hash", runHash);
        fingerprint.put("ts", Instant.now().toString());
        fingerprint.put("gitCommit", gitCommit != null ? gitCommit : "unknown");
        fingerprint.put("configHash", configHash);
        fingerprint.put("engineVersion", engineVersion != null ? engineVersion : "unknown");
        return fingerprint;
    }

    private static String canonicalJson(Object o) {
        try {
            return CANON.writeValueAsString(o);
        } catch (JsonProcessingException e) {
            throw new RuntimeException("Ошибка канонической сериализации конфига", e);
        }
    }

    private static String sha256(String s) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(s.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(hash);
        } catch (Exception e) {
            throw new RuntimeException("SHA-256 недоступен", e);
        }
    }
}


