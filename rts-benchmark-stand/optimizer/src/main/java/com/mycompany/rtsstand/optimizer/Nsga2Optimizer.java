package com.mycompany.rtsstand.optimizer;

import com.mycompany.rtsstand.balance.ir.ObjectiveVector;
import com.mycompany.rtsstand.balance.ir.ParetoEntry;
import com.mycompany.rtsstand.balance.ir.ParameterDef;
import com.mycompany.rtsstand.balance.ir.ParameterSchema;
import com.mycompany.rtsstand.balance.ir.ParameterVector;
import com.mycompany.rtsstand.balance.ir.VerificationResult;
import org.moeaframework.algorithm.NSGAII;
import org.moeaframework.core.PRNG;
import org.moeaframework.core.Solution;
import org.moeaframework.core.comparator.ParetoConstraintComparator;
import org.moeaframework.core.initialization.Initialization;
import org.moeaframework.core.initialization.RandomInitialization;
import org.moeaframework.core.operator.CompoundVariation;
import org.moeaframework.core.operator.Variation;
import org.moeaframework.core.operator.real.PM;
import org.moeaframework.core.operator.real.SBX;
import org.moeaframework.core.population.NondominatedPopulation;
import org.moeaframework.core.population.NondominatedSortingPopulation;
import org.moeaframework.core.selection.TournamentSelection;
import org.moeaframework.core.variable.RealVariable;
import org.moeaframework.problem.Problem;

import java.io.IOException;
import java.nio.file.Path;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.TreeMap;
import java.util.function.BiFunction;
import java.util.function.Function;

/**
 * Оркестрация NSGA-II на базе MOEA Framework.
 *
 * Конвенция целей:
 * - fairness: min
 * - diversity: max (в MOEA передаём как -diversity для минимизации)
 * - apmProxy: min
 * - avgDuration: min
 *
 * Гарантия: self-play вызывается только если все Verifier-ы вернули ok=true.
 */
public final class Nsga2Optimizer {

    /**
     * Запускает NSGA-II и возвращает Парето-фронт (только feasible решения).
     *
     * @param schema          схема параметров (переменные решения)
     * @param config          конфиг NSGA-II
     * @param verifyStatic    статический пред-фильтр (обязателен)
     * @param verifyUppaal    UPPAAL/model-checking (может быть null; будет использоваться только если enableUppaalVerifier=true)
     * @param selfPlay        self-play оценка (обязателен)
     * @param cache           кэш (может быть null)
     * @param outDir          директория runs/<runId> (может быть null, тогда не пишем файлы)
     * @param progressListener listener для отслеживания прогресса (может быть null)
     */
    public List<ParetoEntry> optimize(
            ParameterSchema schema,
            Nsga2Config config,
            BiFunction<ParameterVector, ParameterSchema, VerificationResult> verifyStatic,
            BiFunction<ParameterVector, ParameterSchema, VerificationResult> verifyUppaal,
            Function<ParameterVector, ObjectiveVector> selfPlay,
            EvaluationCache cache,
            Path outDir,
            OptimizationProgressListener progressListener
    ) throws IOException {
        Objects.requireNonNull(schema, "schema");
        Objects.requireNonNull(config, "config");
        Objects.requireNonNull(verifyStatic, "verifyStatic");
        Objects.requireNonNull(selfPlay, "selfPlay");

        PRNG.setSeed(config.seed());

        Problem problem = new BalanceProblem(schema, config, verifyStatic, verifyUppaal, selfPlay, cache);

        int nVars = problem.getNumberOfVariables();
        double mutationProb = nVars > 0 ? 1.0 / nVars : 1.0;

        Variation crossover = new SBX(1.0, 15.0);
        Variation mutation = new PM(mutationProb, 20.0);
        Variation variation = new CompoundVariation(crossover, mutation);

        var selection = new TournamentSelection(2, new ParetoConstraintComparator());

        Initialization init = config.latinHypercubeInit()
                ? new LatinHypercubeInitialization(problem)
                : new RandomInitialization(problem);

        NSGAII algorithm = new NSGAII(
                problem,
                config.populationSize(),
                new NondominatedSortingPopulation(),
                null,
                selection,
                variation,
                init
        );

        // Используем step() в цикле для отслеживания прогресса в реальном времени
        int maxEvaluations = config.maxEvaluations();
        while (algorithm.getNumberOfEvaluations() < maxEvaluations) {
            algorithm.step();
            
            // Отслеживание прогресса
            if (progressListener != null) {
                int evaluations = algorithm.getNumberOfEvaluations();
                NondominatedPopulation currentResult = algorithm.getResult();
                
                // Подсчитываем feasible решения в текущем парето-фронте
                int paretoSize = 0;
                double bestFairness = Double.POSITIVE_INFINITY;
                double bestDiversity = Double.NEGATIVE_INFINITY;
                double bestApm = Double.POSITIVE_INFINITY;
                double bestDuration = Double.POSITIVE_INFINITY;
                
                for (Solution s : currentResult) {
                    if (!s.violatesConstraints()) {
                        paretoSize++;
                        double[] objectives = s.getObjectiveValues();
                        if (objectives.length >= 4) {
                            double fairness = objectives[0];
                            double diversity = -objectives[1]; // инвертируем обратно
                            double apm = objectives[2];
                            double duration = objectives[3];
                            
                            if (fairness < bestFairness) bestFairness = fairness;
                            if (diversity > bestDiversity) bestDiversity = diversity;
                            if (apm < bestApm) bestApm = apm;
                            if (duration < bestDuration) bestDuration = duration;
                        }
                    }
                }
                
                // Если нет feasible решений, используем значения по умолчанию
                if (paretoSize == 0) {
                    bestFairness = Double.NaN;
                    bestDiversity = Double.NaN;
                    bestApm = Double.NaN;
                    bestDuration = Double.NaN;
                }
                
                progressListener.onProgress(
                        evaluations,
                        maxEvaluations,
                        paretoSize,
                        bestFairness,
                        bestDiversity,
                        bestApm,
                        bestDuration
                );
            }
        }

        NondominatedPopulation result = algorithm.getResult();
        
        // Финальный вызов listener
        if (progressListener != null) {
            int finalParetoSize = 0;
            for (Solution s : result) {
                if (!s.violatesConstraints()) {
                    finalParetoSize++;
                }
            }
            progressListener.onComplete(algorithm.getNumberOfEvaluations(), finalParetoSize);
        }

        var paretoBuilder = new java.util.ArrayList<ParetoEntry>();
        for (Solution s : result) {
            if (s.violatesConstraints()) continue;
            paretoBuilder.add(toParetoEntry(s, schema, config));
        }
        List<ParetoEntry> pareto = List.copyOf(paretoBuilder);

        if (outDir != null) {
            ParetoIo.writePareto(outDir, schema, pareto);
        }

        problem.close();
        return pareto;
    }

    /**
     * MOEA Problem: переменные соответствуют ParameterSchema (все как RealVariable, квантование по step).
     * Ограничение: 1 constraint (0 = feasible, 1 = infeasible).
     */
    static final class BalanceProblem implements Problem {
        private final ParameterSchema schema;
        private final Nsga2Config cfg;
        private final BiFunction<ParameterVector, ParameterSchema, VerificationResult> verifyStatic;
        private final BiFunction<ParameterVector, ParameterSchema, VerificationResult> verifyUppaal;
        private final Function<ParameterVector, ObjectiveVector> selfPlay;
        private final EvaluationCache cache;

        BalanceProblem(
                ParameterSchema schema,
                Nsga2Config cfg,
                BiFunction<ParameterVector, ParameterSchema, VerificationResult> verifyStatic,
                BiFunction<ParameterVector, ParameterSchema, VerificationResult> verifyUppaal,
                Function<ParameterVector, ObjectiveVector> selfPlay,
                EvaluationCache cache
        ) {
            this.schema = schema;
            this.cfg = cfg;
            this.verifyStatic = verifyStatic;
            this.verifyUppaal = verifyUppaal;
            this.selfPlay = selfPlay;
            this.cache = cache != null ? cache : new EvaluationCache();
        }

        @Override
        public String getName() {
            return "BalanceNSGA2";
        }

        @Override
        public int getNumberOfVariables() {
            return schema.parameters() != null ? schema.parameters().size() : 0;
        }

        @Override
        public int getNumberOfObjectives() {
            return 4;
        }

        @Override
        public int getNumberOfConstraints() {
            return 1;
        }

        @Override
        public Solution newSolution() {
            int n = getNumberOfVariables();
            Solution s = new Solution(n, getNumberOfObjectives(), getNumberOfConstraints());
            for (int i = 0; i < n; i++) {
                ParameterDef def = schema.parameters().get(i);
                s.setVariable(i, new RealVariable(def.min(), def.max()));
            }
            return s;
        }

        @Override
        public void evaluate(Solution solution) {
            ParameterVector vector = decodeAndQuantize(solution, schema);
            String key = ParameterVectorHasher.sha256(vector);

            // 1) Static verifier
            VerificationResult staticRes = cache.cacheVerifyStatic.computeIfAbsent(key, k -> verifyStatic.apply(vector, schema));
            if (!staticRes.ok()) {
                solution.setConstraintValue(0, 1.0);
                setInfeasibleObjectives(solution);
                return;
            }

            // 2) Uppaal verifier (опционально)
            if (cfg.enableUppaalVerifier() && verifyUppaal != null) {
                VerificationResult uppaalRes = cache.cacheVerifyUppaal.computeIfAbsent(key, k -> verifyUppaal.apply(vector, schema));
                if (!uppaalRes.ok()) {
                    solution.setConstraintValue(0, 1.0);
                    setInfeasibleObjectives(solution);
                    return;
                }
            }

            // 3) Self-play (только для feasible)
            ObjectiveVector objectives = cache.cacheSelfPlay.computeIfAbsent(key, k -> selfPlay.apply(vector));
            double[] moeaObjectives = toMoeaObjectives(objectives);

            solution.setConstraintValue(0, 0.0);
            solution.setObjectiveValues(moeaObjectives);
        }

        private static void setInfeasibleObjectives(Solution solution) {
            // Большие значения для минимизации — гарантируют, что infeasible не станет "лучшим" по целям.
            for (int i = 0; i < 4; i++) {
                solution.setObjectiveValue(i, 1e9);
            }
        }

        private static double[] toMoeaObjectives(ObjectiveVector original) {
            if (original == null || original.values() == null || original.values().size() < 4) {
                return new double[]{1e9, 1e9, 1e9, 1e9};
            }
            double fairness = original.values().get(0);
            double diversity = original.values().get(1);
            double apm = original.values().get(2);
            double duration = original.values().get(3);
            return new double[]{
                    fairness,
                    -diversity,
                    apm,
                    duration
            };
        }

        @Override
        public void close() {
            // no-op
        }
    }

    static ParameterVector decodeAndQuantize(Solution solution, ParameterSchema schema) {
        Map<String, Double> out = new TreeMap<>();
        int n = schema.parameters() != null ? schema.parameters().size() : 0;

        for (int i = 0; i < n; i++) {
            ParameterDef def = schema.parameters().get(i);
            double raw = ((RealVariable) solution.getVariable(i)).getValue();
            double q = quantize(raw, def.min(), def.max(), def.step());
            out.put(def.name(), q);
        }

        return new ParameterVector(out);
    }

    static double quantize(double value, double min, double max, double step) {
        double v = Math.min(Math.max(value, min), max);
        if (step <= 0) return v;

        double k = (v - min) / step;
        long rk = Math.round(k);
        double q = min + rk * step;
        if (q < min) q = min;
        if (q > max) q = max;
        if (q == 0.0) q = 0.0; // стабилизируем "-0.0"
        return q;
    }

    /**
     * Инициализация Latin Hypercube (LHS) для начальной популяции.
     */
    static final class LatinHypercubeInitialization implements Initialization {
        private final Problem problem;

        LatinHypercubeInitialization(Problem problem) {
            this.problem = problem;
        }

        @Override
        public Solution[] initialize(int populationSize) {
            int n = problem.getNumberOfVariables();
            Solution[] pop = new Solution[populationSize];

            int[][] perm = new int[n][populationSize];
            for (int d = 0; d < n; d++) {
                for (int i = 0; i < populationSize; i++) perm[d][i] = i;
                for (int i = populationSize - 1; i > 0; i--) {
                    int j = PRNG.nextInt(i + 1);
                    int tmp = perm[d][i];
                    perm[d][i] = perm[d][j];
                    perm[d][j] = tmp;
                }
            }

            for (int i = 0; i < populationSize; i++) {
                Solution s = problem.newSolution();
                for (int d = 0; d < n; d++) {
                    RealVariable rv = (RealVariable) s.getVariable(d);
                    double u = (perm[d][i] + PRNG.nextDouble()) / populationSize;
                    double x = rv.getLowerBound() + u * (rv.getUpperBound() - rv.getLowerBound());
                    rv.setValue(x);
                }
                pop[i] = s;
            }

            return pop;
        }
    }

    private static ParetoEntry toParetoEntry(Solution solution, ParameterSchema schema, Nsga2Config cfg) {
        ParameterVector p = decodeAndQuantize(solution, schema);
        double[] moea = solution.getObjectiveValues();
        double fairness = moea.length > 0 ? moea[0] : Double.NaN;
        double diversity = moea.length > 1 ? -moea[1] : Double.NaN;
        double apm = moea.length > 2 ? moea[2] : Double.NaN;
        double duration = moea.length > 3 ? moea[3] : Double.NaN;

        ObjectiveVector objectives = new ObjectiveVector(List.of(fairness, diversity, apm, duration));
        return new ParetoEntry(
                p,
                objectives,
                new VerificationResult(true, "verified", List.of(), Map.of(), null),
                Map.of(
                        "seed", Long.toString(cfg.seed()),
                        "evaluatedAt", Instant.now().toString()
                )
        );
    }
}


