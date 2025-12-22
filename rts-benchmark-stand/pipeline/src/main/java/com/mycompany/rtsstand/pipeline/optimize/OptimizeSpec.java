package com.mycompany.rtsstand.pipeline.optimize;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.mycompany.rtsstand.core.BotSpec;

import java.nio.file.Path;
import java.util.List;
import java.util.Objects;

/**
 * Конфигурация оптимизационного пайплайна (optimize.yaml).
 *
 * Важно: структура соответствует требованиям задания, но часть полей пока используется минимально.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public final class OptimizeSpec {

    public final Run run;
    public final Engine engine;
    public final Assets assets;
    public final Bots bots;
    public final SelfPlay selfplay;
    public final Verifier verifier;
    public final Optimizer optimizer;
    public final Dashboard dashboard;

    public OptimizeSpec(
            @JsonProperty(value = "run", required = true) Run run,
            @JsonProperty(value = "engine", required = true) Engine engine,
            @JsonProperty(value = "assets", required = true) Assets assets,
            @JsonProperty(value = "bots", required = true) Bots bots,
            @JsonProperty(value = "selfplay", required = true) SelfPlay selfplay,
            @JsonProperty(value = "verifier", required = true) Verifier verifier,
            @JsonProperty(value = "optimizer", required = true) Optimizer optimizer,
            @JsonProperty(value = "dashboard", required = true) Dashboard dashboard
    ) {
        this.run = Objects.requireNonNull(run, "run");
        this.engine = Objects.requireNonNull(engine, "engine");
        this.assets = Objects.requireNonNull(assets, "assets");
        this.bots = Objects.requireNonNull(bots, "bots");
        this.selfplay = Objects.requireNonNull(selfplay, "selfplay");
        this.verifier = Objects.requireNonNull(verifier, "verifier");
        this.optimizer = Objects.requireNonNull(optimizer, "optimizer");
        this.dashboard = Objects.requireNonNull(dashboard, "dashboard");
    }

    public void validate() {
        run.validate();
        engine.validate();
        assets.validate();
        bots.validate();
        selfplay.validate();
        verifier.validate();
        optimizer.validate();
        // dashboard может быть выключен

        // Сейчас поддерживаем только NSGA2 и фиксированный набор целей
        if (optimizer.algorithm != Optimizer.Algorithm.NSGA2) {
            throw new IllegalArgumentException("Поддерживается только optimizer.algorithm=NSGA2");
        }

        // Цели: минимизируем fairness, apmDeviation, durationDeviation; максимизируем diversity
        if (optimizer.objectives != null) {
            var min = optimizer.objectives.minimize != null ? optimizer.objectives.minimize : List.of();
            var max = optimizer.objectives.maximize != null ? optimizer.objectives.maximize : List.of();
            // Поддерживаем как старый формат (apmProxy, avgDuration), так и новый (apmDeviation, durationDeviation)
            boolean hasOldFormat = min.containsAll(List.of("fairness", "apmProxy", "avgDuration"));
            boolean hasNewFormat = min.containsAll(List.of("fairness", "apmDeviation", "durationDeviation"));
            if (!hasOldFormat && !hasNewFormat) {
                throw new IllegalArgumentException("optimizer.objectives.minimize должен содержать либо [fairness, apmProxy, avgDuration], либо [fairness, apmDeviation, durationDeviation]");
            }
            if (!max.contains("diversity")) {
                throw new IllegalArgumentException("optimizer.objectives.maximize должен содержать [diversity]");
            }
        }
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public static final class Run {
        public final String runId;      // optional
        public final Path outDir;       // required
        public final long baseSeed;     // required

        public Run(
                @JsonProperty("runId") String runId,
                @JsonProperty(value = "outDir", required = true) Path outDir,
                @JsonProperty(value = "baseSeed", required = true) long baseSeed
        ) {
            this.runId = runId;
            this.outDir = outDir;
            this.baseSeed = baseSeed;
        }

        void validate() {
            if (outDir == null) throw new IllegalArgumentException("run.outDir обязателен");
            if (baseSeed == 0L) {
                // допускаем 0, но это частая ошибка
            }
        }
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public static final class Engine {
        public final String engineId;

        public Engine(@JsonProperty(value = "engineId", required = true) String engineId) {
            this.engineId = engineId;
        }

        void validate() {
            if (engineId == null || engineId.isBlank()) {
                throw new IllegalArgumentException("engine.engineId обязателен");
            }
        }
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public static final class Assets {
        public final List<String> maps;
        public final String unitSetId;
        public final List<String> factions;

        public Assets(
                @JsonProperty(value = "maps", required = true) List<String> maps,
                @JsonProperty(value = "unitSetId", required = true) String unitSetId,
                @JsonProperty(value = "factions", required = true) List<String> factions
        ) {
            this.maps = maps;
            this.unitSetId = unitSetId;
            this.factions = factions;
        }

        void validate() {
            if (maps == null || maps.isEmpty()) throw new IllegalArgumentException("assets.maps обязателен (не пустой)");
            if (unitSetId == null || unitSetId.isBlank()) throw new IllegalArgumentException("assets.unitSetId обязателен");
            if (factions == null || factions.isEmpty()) throw new IllegalArgumentException("assets.factions обязателен (не пустой)");
        }
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public static final class Bots {
        public final List<BotSpec> portfolio;

        public Bots(@JsonProperty(value = "portfolio", required = true) List<BotSpec> portfolio) {
            this.portfolio = portfolio;
        }

        void validate() {
            if (portfolio == null || portfolio.size() < 2) {
                throw new IllegalArgumentException("bots.portfolio должен содержать минимум 2 бота");
            }
        }
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public static final class SelfPlay {
        public final int repeatsPerPair;
        public final int maxTicks;
        public final Scheduler scheduler;
        public final Parallelism parallelism;

        public SelfPlay(
                @JsonProperty(value = "repeatsPerPair", required = true) int repeatsPerPair,
                @JsonProperty(value = "maxTicks", required = true) int maxTicks,
                @JsonProperty(value = "scheduler", required = true) Scheduler scheduler,
                @JsonProperty(value = "parallelism", required = true) Parallelism parallelism
        ) {
            this.repeatsPerPair = repeatsPerPair;
            this.maxTicks = maxTicks;
            this.scheduler = scheduler;
            this.parallelism = parallelism;
        }

        void validate() {
            if (repeatsPerPair <= 0) throw new IllegalArgumentException("selfplay.repeatsPerPair должен быть > 0");
            if (maxTicks <= 0) throw new IllegalArgumentException("selfplay.maxTicks должен быть > 0");
            if (scheduler == null) throw new IllegalArgumentException("selfplay.scheduler обязателен");
            if (parallelism == null) throw new IllegalArgumentException("selfplay.parallelism обязателен");
            parallelism.validate();

            if (scheduler.swapSides != null && !scheduler.swapSides) {
                throw new IllegalArgumentException("selfplay.scheduler.swapSides должен быть true");
            }
        }

        @JsonIgnoreProperties(ignoreUnknown = true)
        public static final class Scheduler {
            public final String type; // ожидаем round-robin
            public final Boolean swapSides;

            public Scheduler(
                    @JsonProperty(value = "type", required = true) String type,
                    @JsonProperty("swapSides") Boolean swapSides
            ) {
                this.type = type;
                this.swapSides = swapSides;
            }
        }

        @JsonIgnoreProperties(ignoreUnknown = true)
        public static final class Parallelism {
            public final Mode mode;
            public final int workers;

            public Parallelism(
                    @JsonProperty(value = "mode", required = true) Mode mode,
                    @JsonProperty(value = "workers", required = true) int workers
            ) {
                this.mode = mode;
                this.workers = workers;
            }

            void validate() {
                if (mode == null) throw new IllegalArgumentException("selfplay.parallelism.mode обязателен");
                if (workers <= 0) throw new IllegalArgumentException("selfplay.parallelism.workers должен быть > 0");
            }

            public enum Mode {
                IN_PROCESS,
                PROCESS
            }
        }
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public static final class Verifier {
        public final boolean enableStatic;
        public final boolean enableUppaal;
        public final Uppaal uppaal;

        public Verifier(
                @JsonProperty("enableStatic") Boolean enableStatic,
                @JsonProperty("enableUppaal") Boolean enableUppaal,
                @JsonProperty("uppaal") Uppaal uppaal
        ) {
            this.enableStatic = enableStatic != null ? enableStatic : true;
            this.enableUppaal = enableUppaal != null ? enableUppaal : false;
            this.uppaal = uppaal;
        }

        void validate() {
            if (enableUppaal && uppaal == null) {
                throw new IllegalArgumentException("verifier.uppaal обязателен при enableUppaal=true");
            }
            if (uppaal != null) uppaal.validate();
        }

        @JsonIgnoreProperties(ignoreUnknown = true)
        public static final class Uppaal {
            public final Path verifytaPath;
            public final Path uppaalHome;
            public final long timeoutMs;

            public Uppaal(
                    @JsonProperty("verifytaPath") Path verifytaPath,
                    @JsonProperty("uppaalHome") Path uppaalHome,
                    @JsonProperty("timeoutMs") Long timeoutMs
            ) {
                this.verifytaPath = verifytaPath;
                this.uppaalHome = uppaalHome;
                this.timeoutMs = timeoutMs != null ? timeoutMs : 30_000L;
            }

            void validate() {
                if (timeoutMs <= 0) throw new IllegalArgumentException("verifier.uppaal.timeoutMs должен быть > 0");
                // verifytaPath/uppaalHome могут быть null: разрешаем через env UPPAAL_HOME
            }
        }
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public static final class Optimizer {
        public final Algorithm algorithm;
        public final Budget budget;
        public final Initialization initialization;
        public final Objectives objectives;
        public final Constraints constraints;
        public final Caching caching;

        public Optimizer(
                @JsonProperty(value = "algorithm", required = true) Algorithm algorithm,
                @JsonProperty(value = "budget", required = true) Budget budget,
                @JsonProperty(value = "initialization", required = true) Initialization initialization,
                @JsonProperty(value = "objectives", required = true) Objectives objectives,
                @JsonProperty(value = "constraints", required = true) Constraints constraints,
                @JsonProperty(value = "caching", required = true) Caching caching
        ) {
            this.algorithm = algorithm;
            this.budget = budget;
            this.initialization = initialization;
            this.objectives = objectives;
            this.constraints = constraints;
            this.caching = caching;
        }

        void validate() {
            if (algorithm == null) throw new IllegalArgumentException("optimizer.algorithm обязателен");
            if (budget == null) throw new IllegalArgumentException("optimizer.budget обязателен");
            if (initialization == null) throw new IllegalArgumentException("optimizer.initialization обязателен");
            if (objectives == null) throw new IllegalArgumentException("optimizer.objectives обязателен");
            if (constraints == null) throw new IllegalArgumentException("optimizer.constraints обязателен");
            if (caching == null) throw new IllegalArgumentException("optimizer.caching обязателен");
            budget.validate();
            initialization.validate();
            constraints.validate();
            caching.validate();
        }

        public enum Algorithm {
            NSGA2
        }

        @JsonIgnoreProperties(ignoreUnknown = true)
        public static final class Budget {
            public final Integer evaluations;
            public final Integer generations;
            public final int populationSize;
            public final Integer offspringSize;

            public Budget(
                    @JsonProperty("evaluations") Integer evaluations,
                    @JsonProperty("generations") Integer generations,
                    @JsonProperty(value = "populationSize", required = true) int populationSize,
                    @JsonProperty("offspringSize") Integer offspringSize
            ) {
                this.evaluations = evaluations;
                this.generations = generations;
                this.populationSize = populationSize;
                this.offspringSize = offspringSize;
            }

            void validate() {
                if (populationSize <= 0) throw new IllegalArgumentException("optimizer.budget.populationSize должен быть > 0");
                if (evaluations == null && generations == null) {
                    throw new IllegalArgumentException("optimizer.budget.evaluations или generations обязателен");
                }
                if (evaluations != null && evaluations <= 0) throw new IllegalArgumentException("optimizer.budget.evaluations должен быть > 0");
                if (generations != null && generations <= 0) throw new IllegalArgumentException("optimizer.budget.generations должен быть > 0");
            }
        }

        @JsonIgnoreProperties(ignoreUnknown = true)
        public static final class Initialization {
            public final boolean latinHypercubeInit;
            public final Integer initialSamples;

            public Initialization(
                    @JsonProperty("latinHypercubeInit") Boolean latinHypercubeInit,
                    @JsonProperty("initialSamples") Integer initialSamples
            ) {
                this.latinHypercubeInit = latinHypercubeInit != null ? latinHypercubeInit : true;
                this.initialSamples = initialSamples;
            }

            void validate() {
                if (initialSamples != null && initialSamples <= 0) {
                    throw new IllegalArgumentException("optimizer.initialization.initialSamples должен быть > 0");
                }
            }
        }

        @JsonIgnoreProperties(ignoreUnknown = true)
        public static final class Objectives {
            public final List<String> minimize;
            public final List<String> maximize;

            public Objectives(
                    @JsonProperty("minimize") List<String> minimize,
                    @JsonProperty("maximize") List<String> maximize
            ) {
                this.minimize = minimize;
                this.maximize = maximize;
            }
        }

        @JsonIgnoreProperties(ignoreUnknown = true)
        public static final class Constraints {
            public final boolean discardInfeasible;

            public Constraints(@JsonProperty("discardInfeasible") Boolean discardInfeasible) {
                this.discardInfeasible = discardInfeasible != null ? discardInfeasible : true;
            }

            void validate() {
                // ok
            }
        }

        @JsonIgnoreProperties(ignoreUnknown = true)
        public static final class Caching {
            public final boolean enabled;
            public final Path dir;

            public Caching(
                    @JsonProperty("enabled") Boolean enabled,
                    @JsonProperty("dir") Path dir
            ) {
                this.enabled = enabled != null ? enabled : true;
                this.dir = dir;
            }

            void validate() {
                if (enabled && dir == null) {
                    throw new IllegalArgumentException("optimizer.caching.dir обязателен при enabled=true");
                }
            }
        }
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public static final class Dashboard {
        public final boolean enabled;

        public Dashboard(@JsonProperty("enabled") Boolean enabled) {
            this.enabled = enabled != null ? enabled : true;
        }
    }
}


