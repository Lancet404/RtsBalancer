package com.mycompany.rtsstand.core;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.*;

/**
 * Спецификация эксперимента/бенчмарка.
 */
public class ExperimentSpec {
    private final String engineId;
    private final List<String> maps;
    private final String unitSetId;
    private final List<String> factions;
    private final List<String> bots;
    private final int repeats;
    private final int maxTicks;
    private final SeedPolicy seedPolicy;
    private final int parallelism;
    private final LoggingConfig logging;

    @JsonCreator
    public ExperimentSpec(
            @JsonProperty(value = "engineId", required = true) String engineId,
            @JsonProperty(value = "maps", required = true) List<String> maps,
            @JsonProperty(value = "unitSetId", required = true) String unitSetId,
            @JsonProperty(value = "factions", required = true) List<String> factions,
            @JsonProperty(value = "bots", required = true) List<String> bots,
            @JsonProperty(value = "repeats", required = true) int repeats,
            @JsonProperty(value = "maxTicks", required = true) int maxTicks,
            @JsonProperty("seedPolicy") SeedPolicy seedPolicy,
            @JsonProperty("parallelism") Integer parallelism,
            @JsonProperty("logging") LoggingConfig logging) {
        this.engineId = Objects.requireNonNull(engineId, "engineId не может быть null");
        this.maps = List.copyOf(Objects.requireNonNull(maps, "maps не может быть null"));
        this.unitSetId = Objects.requireNonNull(unitSetId, "unitSetId не может быть null");
        this.factions = List.copyOf(Objects.requireNonNull(factions, "factions не может быть null"));
        this.bots = List.copyOf(Objects.requireNonNull(bots, "bots не может быть null"));
        this.repeats = repeats;
        this.maxTicks = maxTicks;
        this.seedPolicy = seedPolicy != null ? seedPolicy : SeedPolicy.DETERMINISTIC;
        this.parallelism = parallelism != null ? parallelism : 1;
        this.logging = logging != null ? logging : LoggingConfig.defaultConfig();
        
        validate();
    }

    private void validate() {
        if (engineId.isBlank()) {
            throw new IllegalArgumentException("engineId не может быть пустым");
        }
        if (maps.isEmpty()) {
            throw new IllegalArgumentException("maps должен содержать хотя бы одну карту");
        }
        if (unitSetId.isBlank()) {
            throw new IllegalArgumentException("unitSetId не может быть пустым");
        }
        if (factions.isEmpty()) {
            throw new IllegalArgumentException("factions должен содержать хотя бы одну фракцию");
        }
        if (bots.size() < 2) {
            throw new IllegalArgumentException("bots должен содержать минимум 2 бота");
        }
        if (repeats <= 0) {
            throw new IllegalArgumentException("repeats должен быть положительным");
        }
        if (maxTicks <= 0) {
            throw new IllegalArgumentException("maxTicks должен быть положительным");
        }
        if (parallelism <= 0) {
            throw new IllegalArgumentException("parallelism должен быть положительным");
        }
        
        // Проверка уникальности
        if (bots.size() != new HashSet<>(bots).size()) {
            throw new IllegalArgumentException("bots содержит дубликаты");
        }
    }

    public String getEngineId() {
        return engineId;
    }

    public List<String> getMaps() {
        return maps;
    }

    public String getUnitSetId() {
        return unitSetId;
    }

    public List<String> getFactions() {
        return factions;
    }

    public List<String> getBots() {
        return bots;
    }

    public int getRepeats() {
        return repeats;
    }

    public int getMaxTicks() {
        return maxTicks;
    }

    public SeedPolicy getSeedPolicy() {
        return seedPolicy;
    }

    public int getParallelism() {
        return parallelism;
    }

    public LoggingConfig getLogging() {
        return logging;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        ExperimentSpec that = (ExperimentSpec) o;
        return repeats == that.repeats &&
                maxTicks == that.maxTicks &&
                parallelism == that.parallelism &&
                engineId.equals(that.engineId) &&
                maps.equals(that.maps) &&
                unitSetId.equals(that.unitSetId) &&
                factions.equals(that.factions) &&
                bots.equals(that.bots) &&
                seedPolicy == that.seedPolicy &&
                logging.equals(that.logging);
    }

    @Override
    public int hashCode() {
        return Objects.hash(engineId, maps, unitSetId, factions, bots, 
                           repeats, maxTicks, seedPolicy, parallelism, logging);
    }

    @Override
    public String toString() {
        return "ExperimentSpec{engineId='" + engineId + "', " +
               "bots=" + bots.size() + ", maps=" + maps.size() + 
               ", repeats=" + repeats + "}";
    }

    /**
     * Конфигурация логирования.
     */
    public static class LoggingConfig {
        private final boolean verbose;
        private final boolean saveReplays;
        private final boolean saveTraces;

        @JsonCreator
        public LoggingConfig(
                @JsonProperty("verbose") Boolean verbose,
                @JsonProperty("saveReplays") Boolean saveReplays,
                @JsonProperty("saveTraces") Boolean saveTraces) {
            this.verbose = verbose != null ? verbose : false;
            this.saveReplays = saveReplays != null ? saveReplays : false;
            this.saveTraces = saveTraces != null ? saveTraces : false;
        }

        public static LoggingConfig defaultConfig() {
            return new LoggingConfig(false, false, false);
        }

        public boolean isVerbose() {
            return verbose;
        }

        public boolean isSaveReplays() {
            return saveReplays;
        }

        public boolean isSaveTraces() {
            return saveTraces;
        }

        @Override
        public boolean equals(Object o) {
            if (this == o) return true;
            if (o == null || getClass() != o.getClass()) return false;
            LoggingConfig that = (LoggingConfig) o;
            return verbose == that.verbose &&
                    saveReplays == that.saveReplays &&
                    saveTraces == that.saveTraces;
        }

        @Override
        public int hashCode() {
            return Objects.hash(verbose, saveReplays, saveTraces);
        }
    }
}

