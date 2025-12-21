package com.mycompany.rtsstand.core.util;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.mycompany.rtsstand.core.ExperimentSpec;
import com.mycompany.rtsstand.core.RunFingerprint;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Instant;

/**
 * Вычислитель отпечатков (fingerprints) для воспроизводимости экспериментов.
 */
public class FingerprintComputer {
    private final ObjectMapper mapper;

    /**
     * Создает компьютер с настроенным ObjectMapper для канонической сериализации.
     */
    public FingerprintComputer() {
        this.mapper = new ObjectMapper();
        // Настройки для канонического (воспроизводимого) JSON
        mapper.configure(SerializationFeature.ORDER_MAP_ENTRIES_BY_KEYS, true);
        mapper.configure(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS, false);
    }

    /**
     * Вычисляет fingerprint для спецификации эксперимента.
     * 
     * @param spec спецификация эксперимента
     * @param gitCommit опциональный git commit
     * @param engineVersion опциональная версия движка
     * @return отпечаток запуска
     */
    public RunFingerprint compute(ExperimentSpec spec, 
                                   String gitCommit, 
                                   String engineVersion) {
        String configHash = computeConfigHash(spec);
        String combinedHash = computeCombinedHash(configHash, gitCommit, engineVersion);
        
        return new RunFingerprint(
            combinedHash,
            Instant.now(),
            gitCommit,
            configHash,
            engineVersion
        );
    }

    /**
     * Вычисляет fingerprint только из спецификации.
     * 
     * @param spec спецификация эксперимента
     * @return отпечаток запуска
     */
    public RunFingerprint compute(ExperimentSpec spec) {
        return compute(spec, null, null);
    }

    /**
     * Вычисляет хеш конфигурации.
     * 
     * @param spec спецификация эксперимента
     * @return SHA-256 хеш канонического JSON представления
     */
    public String computeConfigHash(ExperimentSpec spec) {
        try {
            // Сериализуем в канонический JSON
            String canonicalJson = mapper.writeValueAsString(spec);
            
            // Вычисляем SHA-256
            return sha256(canonicalJson);
        } catch (JsonProcessingException e) {
            throw new RuntimeException("Ошибка сериализации ExperimentSpec", e);
        }
    }

    /**
     * Вычисляет комбинированный хеш из configHash и дополнительных параметров.
     */
    private String computeCombinedHash(String configHash, 
                                       String gitCommit, 
                                       String engineVersion) {
        StringBuilder combined = new StringBuilder(configHash);
        
        if (gitCommit != null && !gitCommit.isBlank()) {
            combined.append("|git:").append(gitCommit);
        }
        if (engineVersion != null && !engineVersion.isBlank()) {
            combined.append("|engine:").append(engineVersion);
        }
        
        return sha256(combined.toString());
    }

    /**
     * Вычисляет SHA-256 хеш строки.
     * 
     * @param input входная строка
     * @return hex представление хеша
     */
    private String sha256(String input) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(input.getBytes(StandardCharsets.UTF_8));
            return bytesToHex(hash);
        } catch (NoSuchAlgorithmException e) {
            throw new RuntimeException("SHA-256 не доступен", e);
        }
    }

    /**
     * Преобразует массив байт в hex строку.
     */
    private String bytesToHex(byte[] bytes) {
        StringBuilder result = new StringBuilder();
        for (byte b : bytes) {
            result.append(String.format("%02x", b));
        }
        return result.toString();
    }

    /**
     * Проверяет, совпадает ли fingerprint с заданной спецификацией.
     * 
     * @param fingerprint отпечаток для проверки
     * @param spec спецификация эксперимента
     * @return true, если configHash совпадает
     */
    public boolean verify(RunFingerprint fingerprint, ExperimentSpec spec) {
        String expectedHash = computeConfigHash(spec);
        return expectedHash.equals(fingerprint.getConfigHash());
    }
}

