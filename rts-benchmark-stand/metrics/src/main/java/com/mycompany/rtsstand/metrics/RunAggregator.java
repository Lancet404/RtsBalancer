package com.mycompany.rtsstand.metrics;

import com.mycompany.rtsstand.core.MatchResult;
import com.mycompany.rtsstand.core.MatchSpec;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.*;
import java.util.stream.Collectors;

/**
 * Агрегирует метрики по множеству матчей.
 */
public class RunAggregator {
    private static final Logger log = LoggerFactory.getLogger(RunAggregator.class);
    
    private final MatchMetricsComputer computer = new MatchMetricsComputer();
    
    /**
     * Строит полный отчёт агрегированных метрик.
     * 
     * @param results результаты матчей
     * @param matchSpecs спецификации матчей (для связи matchId -> боты)
     * @return агрегированные метрики
     */
    public AggregatedMetrics aggregate(List<MatchResult> results, List<MatchSpec> matchSpecs) {
        Objects.requireNonNull(results, "results не может быть null");
        Objects.requireNonNull(matchSpecs, "matchSpecs не может быть null");
        
        // Создаем lookup map
        // При дубликатах matchId берём первый (такое возможно для повторных матчей)
        Map<String, MatchSpec> specByMatchId = matchSpecs.stream()
                .collect(Collectors.toMap(
                        MatchSpec::getMatchId, 
                        spec -> spec,
                        (existing, replacement) -> existing  // при дубликате берём первый
                ));
        
        // Вычисляем метрики
        WinrateMatrix winrates = computeWinrateMatrix(results, specByMatchId);
        double fairness = computeFairness(winrates);
        DurationStats durationStats = computeDurationStats(results);
        ApmStats apmStats = computeApmStats(results);
        DiversityMetrics diversity = computeDiversity(results); // пока заглушка
        
        return new AggregatedMetrics(winrates, fairness, durationStats, apmStats, diversity);
    }
    
    /**
     * Вычисляет матрицу winrate.
     * 
     * Учитывает swap: если botA играл против botB, то учитываются оба матча
     * (прямой и swap) для получения fair winrate.
     */
    private WinrateMatrix computeWinrateMatrix(
            List<MatchResult> results,
            Map<String, MatchSpec> specByMatchId) {
        
        Map<String, Map<String, WinrateData>> matrix = new HashMap<>();
        
        // Группируем результаты по парам ботов
        for (MatchResult result : results) {
            MatchSpec spec = specByMatchId.get(result.getMatchId());
            if (spec == null) {
                log.warn("MatchSpec не найден для matchId: {}", result.getMatchId());
                continue;
            }
            
            String botA = spec.getBotA();
            String botB = spec.getBotB();
            
            // Инициализируем структуру если нужно
            matrix.putIfAbsent(botA, new HashMap<>());
            matrix.putIfAbsent(botB, new HashMap<>());
            
            WinrateData dataAB = matrix.get(botA).computeIfAbsent(
                    botB, k -> new WinrateData());
            WinrateData dataBA = matrix.get(botB).computeIfAbsent(
                    botA, k -> new WinrateData());
            
            // Обновляем статистику
            if (computer.isWinnerA(result)) {
                dataAB.wins++;
                dataBA.losses++;
            } else if (computer.isWinnerB(result)) {
                dataAB.losses++;
                dataBA.wins++;
            } else {
                dataAB.draws++;
                dataBA.draws++;
            }
            
            dataAB.total++;
            dataBA.total++;
        }
        
        return new WinrateMatrix(matrix);
    }
    
    /**
     * Вычисляет fairness: среднее |winrate - 0.5| по всем парам.
     * 
     * Fairness близкий к 0 означает, что игра сбалансирована.
     * Fairness близкий к 0.5 означает, что один бот всегда выигрывает.
     */
    private double computeFairness(WinrateMatrix winrates) {
        List<Double> deviations = new ArrayList<>();
        
        for (Map.Entry<String, Map<String, WinrateData>> entry : winrates.getMatrix().entrySet()) {
            for (WinrateData data : entry.getValue().values()) {
                double winrate = data.getWinrate();
                double deviation = Math.abs(winrate - 0.5);
                deviations.add(deviation);
            }
        }
        
        if (deviations.isEmpty()) {
            return 0.0;
        }
        
        return deviations.stream()
                .mapToDouble(Double::doubleValue)
                .average()
                .orElse(0.0);
    }
    
    /**
     * Вычисляет статистику по длительности матчей.
     */
    private DurationStats computeDurationStats(List<MatchResult> results) {
        if (results.isEmpty()) {
            return new DurationStats(0, 0, 0);
        }
        
        List<Integer> durations = results.stream()
                .map(computer::getDuration)
                .sorted()
                .collect(Collectors.toList());
        
        double avg = durations.stream()
                .mapToInt(Integer::intValue)
                .average()
                .orElse(0.0);
        
        int median = durations.get(durations.size() / 2);
        
        int p95Index = (int) Math.ceil(durations.size() * 0.95) - 1;
        p95Index = Math.min(p95Index, durations.size() - 1);
        int p95 = durations.get(p95Index);
        
        return new DurationStats(avg, median, p95);
    }
    
    /**
     * Вычисляет статистику APM.
     */
    private ApmStats computeApmStats(List<MatchResult> results) {
        if (results.isEmpty()) {
            return new ApmStats(0, 0, 0, 0);
        }
        
        List<Double> apmsA = results.stream()
                .map(computer::getApmProxyA)
                .filter(apm -> apm > 0)
                .collect(Collectors.toList());
        
        List<Double> apmsB = results.stream()
                .map(computer::getApmProxyB)
                .filter(apm -> apm > 0)
                .collect(Collectors.toList());
        
        double avgApmA = apmsA.isEmpty() ? 0.0 : 
                apmsA.stream().mapToDouble(Double::doubleValue).average().orElse(0.0);
        double avgApmB = apmsB.isEmpty() ? 0.0 :
                apmsB.stream().mapToDouble(Double::doubleValue).average().orElse(0.0);
        
        double maxApmA = apmsA.isEmpty() ? 0.0 :
                apmsA.stream().mapToDouble(Double::doubleValue).max().orElse(0.0);
        double maxApmB = apmsB.isEmpty() ? 0.0 :
                apmsB.stream().mapToDouble(Double::doubleValue).max().orElse(0.0);
        
        return new ApmStats(avgApmA, avgApmB, maxApmA, maxApmB);
    }
    
    /**
     * Вычисляет метрики разнообразия (пока заглушка).
     */
    private DiversityMetrics computeDiversity(List<MatchResult> results) {
        // TODO: реализовать позже на основе composition
        return new DiversityMetrics(0.0, "not_implemented");
    }
    
    /**
     * Агрегированные метрики.
     */
    public static class AggregatedMetrics {
        private final WinrateMatrix winrates;
        private final double fairness;
        private final DurationStats durationStats;
        private final ApmStats apmStats;
        private final DiversityMetrics diversity;
        
        public AggregatedMetrics(
                WinrateMatrix winrates,
                double fairness,
                DurationStats durationStats,
                ApmStats apmStats,
                DiversityMetrics diversity) {
            this.winrates = winrates;
            this.fairness = fairness;
            this.durationStats = durationStats;
            this.apmStats = apmStats;
            this.diversity = diversity;
        }
        
        public WinrateMatrix getWinrates() {
            return winrates;
        }
        
        public double getFairness() {
            return fairness;
        }
        
        public DurationStats getDurationStats() {
            return durationStats;
        }
        
        public ApmStats getApmStats() {
            return apmStats;
        }
        
        public DiversityMetrics getDiversity() {
            return diversity;
        }
    }
    
    /**
     * Матрица winrate.
     */
    public static class WinrateMatrix {
        private final Map<String, Map<String, WinrateData>> matrix;
        
        public WinrateMatrix(Map<String, Map<String, WinrateData>> matrix) {
            this.matrix = matrix;
        }
        
        public Map<String, Map<String, WinrateData>> getMatrix() {
            return matrix;
        }
        
        /**
         * Получает winrate для пары (botA, botB).
         */
        public double getWinrate(String botA, String botB) {
            if (matrix.containsKey(botA) && matrix.get(botA).containsKey(botB)) {
                return matrix.get(botA).get(botB).getWinrate();
            }
            return 0.0;
        }
    }
    
    /**
     * Данные winrate для одной пары ботов.
     */
    public static class WinrateData {
        private int wins = 0;
        private int losses = 0;
        private int draws = 0;
        private int total = 0;
        
        public int getWins() {
            return wins;
        }
        
        public int getLosses() {
            return losses;
        }
        
        public int getDraws() {
            return draws;
        }
        
        public int getTotal() {
            return total;
        }
        
        public double getWinrate() {
            if (total == 0) return 0.0;
            return (double) wins / total;
        }
        
        @Override
        public String toString() {
            return String.format("WinrateData{%d-%d-%d, wr=%.2f}", 
                    wins, losses, draws, getWinrate());
        }
    }
    
    /**
     * Статистика длительности.
     */
    public static class DurationStats {
        private final double avg;
        private final int median;
        private final int p95;
        
        public DurationStats(double avg, int median, int p95) {
            this.avg = avg;
            this.median = median;
            this.p95 = p95;
        }
        
        public double getAvg() {
            return avg;
        }
        
        public int getMedian() {
            return median;
        }
        
        public int getP95() {
            return p95;
        }
    }
    
    /**
     * Статистика APM.
     */
    public static class ApmStats {
        private final double avgApmA;
        private final double avgApmB;
        private final double maxApmA;
        private final double maxApmB;
        
        public ApmStats(double avgApmA, double avgApmB, double maxApmA, double maxApmB) {
            this.avgApmA = avgApmA;
            this.avgApmB = avgApmB;
            this.maxApmA = maxApmA;
            this.maxApmB = maxApmB;
        }
        
        public double getAvgApmA() {
            return avgApmA;
        }
        
        public double getAvgApmB() {
            return avgApmB;
        }
        
        public double getMaxApmA() {
            return maxApmA;
        }
        
        public double getMaxApmB() {
            return maxApmB;
        }
    }
    
    /**
     * Метрики разнообразия (пока заглушка).
     */
    public static class DiversityMetrics {
        private final double score;
        private final String status;
        
        public DiversityMetrics(double score, String status) {
            this.score = score;
            this.status = status;
        }
        
        public double getScore() {
            return score;
        }
        
        public String getStatus() {
            return status;
        }
    }
}

