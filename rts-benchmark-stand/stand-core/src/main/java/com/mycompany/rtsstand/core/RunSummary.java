package com.mycompany.rtsstand.core;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.Collections;
import java.util.Map;
import java.util.Objects;

/**
 * Сводная статистика запуска эксперимента.
 */
public class RunSummary {
    private final Map<String, Map<String, Double>> winrateMatrix;
    private final double fairness;
    private final double avgDuration;
    private final Map<String, Double> apmProxy;
    private final Map<String, Object> diversity;

    @JsonCreator
    public RunSummary(
            @JsonProperty(value = "winrateMatrix", required = true) 
            Map<String, Map<String, Double>> winrateMatrix,
            @JsonProperty(value = "fairness", required = true) double fairness,
            @JsonProperty(value = "avgDuration", required = true) double avgDuration,
            @JsonProperty("apmProxy") Map<String, Double> apmProxy,
            @JsonProperty("diversity") Map<String, Object> diversity) {
        this.winrateMatrix = winrateMatrix != null ? 
            deepCopyMatrix(winrateMatrix) : Collections.emptyMap();
        this.fairness = fairness;
        this.avgDuration = avgDuration;
        this.apmProxy = apmProxy != null ? Map.copyOf(apmProxy) : Collections.emptyMap();
        this.diversity = diversity != null ? Map.copyOf(diversity) : Collections.emptyMap();
        
        validate();
    }

    private static Map<String, Map<String, Double>> deepCopyMatrix(
            Map<String, Map<String, Double>> matrix) {
        return matrix.entrySet().stream()
            .collect(java.util.stream.Collectors.toUnmodifiableMap(
                Map.Entry::getKey,
                e -> Map.copyOf(e.getValue())
            ));
    }

    private void validate() {
        if (fairness < 0.0 || fairness > 1.0) {
            throw new IllegalArgumentException(
                "fairness должен быть в диапазоне [0, 1]");
        }
        if (avgDuration < 0) {
            throw new IllegalArgumentException(
                "avgDuration не может быть отрицательным");
        }
        
        // Проверка winrate matrix
        for (var outer : winrateMatrix.entrySet()) {
            for (var inner : outer.getValue().entrySet()) {
                double winrate = inner.getValue();
                if (winrate < 0.0 || winrate > 1.0) {
                    throw new IllegalArgumentException(
                        "winrate должен быть в диапазоне [0, 1]");
                }
            }
        }
    }

    public Map<String, Map<String, Double>> getWinrateMatrix() {
        return winrateMatrix;
    }

    public double getFairness() {
        return fairness;
    }

    public double getAvgDuration() {
        return avgDuration;
    }

    public Map<String, Double> getApmProxy() {
        return apmProxy;
    }

    public Map<String, Object> getDiversity() {
        return diversity;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        RunSummary that = (RunSummary) o;
        return Double.compare(that.fairness, fairness) == 0 &&
                Double.compare(that.avgDuration, avgDuration) == 0 &&
                winrateMatrix.equals(that.winrateMatrix) &&
                apmProxy.equals(that.apmProxy) &&
                diversity.equals(that.diversity);
    }

    @Override
    public int hashCode() {
        return Objects.hash(winrateMatrix, fairness, avgDuration, apmProxy, diversity);
    }

    @Override
    public String toString() {
        return "RunSummary{fairness=" + String.format("%.3f", fairness) + 
               ", avgDuration=" + String.format("%.1f", avgDuration) + 
               ", bots=" + winrateMatrix.size() + "}";
    }
}

