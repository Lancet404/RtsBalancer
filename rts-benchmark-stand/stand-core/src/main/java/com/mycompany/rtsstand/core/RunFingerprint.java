package com.mycompany.rtsstand.core;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.time.Instant;
import java.util.Objects;

/**
 * Отпечаток запуска эксперимента для воспроизводимости.
 */
public class RunFingerprint {
    private final String hash;
    private final Instant createdAt;
    private final String gitCommit;
    private final String configHash;
    private final String engineVersion;

    @JsonCreator
    public RunFingerprint(
            @JsonProperty(value = "hash", required = true) String hash,
            @JsonProperty(value = "createdAt", required = true) 
            @JsonFormat(shape = JsonFormat.Shape.STRING) Instant createdAt,
            @JsonProperty("gitCommit") String gitCommit,
            @JsonProperty(value = "configHash", required = true) String configHash,
            @JsonProperty("engineVersion") String engineVersion) {
        this.hash = Objects.requireNonNull(hash, "hash не может быть null");
        this.createdAt = Objects.requireNonNull(createdAt, "createdAt не может быть null");
        this.gitCommit = gitCommit;
        this.configHash = Objects.requireNonNull(configHash, "configHash не может быть null");
        this.engineVersion = engineVersion;
        
        validate();
    }

    private void validate() {
        if (hash.isBlank()) {
            throw new IllegalArgumentException("hash не может быть пустым");
        }
        if (configHash.isBlank()) {
            throw new IllegalArgumentException("configHash не может быть пустым");
        }
        // Проверка формата SHA-256 (64 hex символа)
        if (!hash.matches("^[a-fA-F0-9]{64}$")) {
            throw new IllegalArgumentException("hash должен быть в формате SHA-256");
        }
        if (!configHash.matches("^[a-fA-F0-9]{64}$")) {
            throw new IllegalArgumentException("configHash должен быть в формате SHA-256");
        }
    }

    public String getHash() {
        return hash;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public String getGitCommit() {
        return gitCommit;
    }

    public String getConfigHash() {
        return configHash;
    }

    public String getEngineVersion() {
        return engineVersion;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        RunFingerprint that = (RunFingerprint) o;
        return hash.equals(that.hash) &&
                createdAt.equals(that.createdAt) &&
                Objects.equals(gitCommit, that.gitCommit) &&
                configHash.equals(that.configHash) &&
                Objects.equals(engineVersion, that.engineVersion);
    }

    @Override
    public int hashCode() {
        return Objects.hash(hash, createdAt, gitCommit, configHash, engineVersion);
    }

    @Override
    public String toString() {
        return "RunFingerprint{hash='" + hash.substring(0, 8) + "...', " +
               "createdAt=" + createdAt + "}";
    }
}

