package com.mycompany.rtsstand.pipeline.optimize;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.databind.json.JsonMapper;
import com.mycompany.rtsstand.balance.ir.ObjectiveVector;
import com.mycompany.rtsstand.balance.ir.VerificationResult;
import com.mycompany.rtsstand.dashboard.MatchRecord;
import com.mycompany.rtsstand.dashboard.RunSummary;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * Disk cache по sha256(ParameterVector).
 *
 * Формат: один файл на ключ (JSON).
 * Структура:
 * - verify-static/<hash>.json  -> VerificationResult
 * - verify-uppaal/<hash>.json  -> VerificationResult
 * - selfplay/<hash>.json       -> CachedSelfPlay
 */
final class PersistentEvaluationCache {

    private static final ObjectMapper JSON = JsonMapper.builder()
            .findAndAddModules()
            .configure(SerializationFeature.ORDER_MAP_ENTRIES_BY_KEYS, true)
            .build();

    private final Path root;

    PersistentEvaluationCache(Path root) {
        this.root = Objects.requireNonNull(root, "root");
    }

    void ensureDirs() throws IOException {
        Files.createDirectories(root.resolve("verify-static"));
        Files.createDirectories(root.resolve("verify-uppaal"));
        Files.createDirectories(root.resolve("selfplay"));
    }

    Optional<VerificationResult> getVerifyStatic(String key) throws IOException {
        return readIfExists(root.resolve("verify-static").resolve(key + ".json"), VerificationResult.class);
    }

    void putVerifyStatic(String key, VerificationResult result) throws IOException {
        write(root.resolve("verify-static").resolve(key + ".json"), result);
    }

    Optional<VerificationResult> getVerifyUppaal(String key) throws IOException {
        return readIfExists(root.resolve("verify-uppaal").resolve(key + ".json"), VerificationResult.class);
    }

    void putVerifyUppaal(String key, VerificationResult result) throws IOException {
        write(root.resolve("verify-uppaal").resolve(key + ".json"), result);
    }

    Optional<CachedSelfPlay> getSelfPlay(String key) throws IOException {
        return readIfExists(root.resolve("selfplay").resolve(key + ".json"), CachedSelfPlay.class);
    }

    void putSelfPlay(String key, CachedSelfPlay payload) throws IOException {
        write(root.resolve("selfplay").resolve(key + ".json"), payload);
    }

    private static <T> Optional<T> readIfExists(Path file, Class<T> cls) throws IOException {
        if (!Files.exists(file)) return Optional.empty();
        return Optional.of(JSON.readValue(file.toFile(), cls));
    }

    private static void write(Path file, Object obj) throws IOException {
        Files.createDirectories(file.getParent());
        JSON.writerWithDefaultPrettyPrinter().writeValue(file.toFile(), obj);
    }

    /**
     * Payload self-play кэша: цели + summary + матч-лист (для dashboard).
     */
    public record CachedSelfPlay(
            ObjectiveVector objectives,
            RunSummary summary,
            List<MatchRecord> matches
    ) {
    }
}


