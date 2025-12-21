package com.mycompany.rtsstand.engine;

import java.util.Collections;
import java.util.Map;
import java.util.Objects;

/**
 * Read-only представление состояния игры.
 * Передается боту для принятия решений.
 */
public class GameStateView {
    private final int tick;
    private final Map<String, Integer> resourcesA;
    private final Map<String, Integer> resourcesB;
    private final UnitsSummary unitsA;
    private final UnitsSummary unitsB;

    public GameStateView(
            int tick,
            Map<String, Integer> resourcesA,
            Map<String, Integer> resourcesB,
            UnitsSummary unitsA,
            UnitsSummary unitsB) {
        this.tick = tick;
        this.resourcesA = resourcesA != null ? 
            Map.copyOf(resourcesA) : Collections.emptyMap();
        this.resourcesB = resourcesB != null ? 
            Map.copyOf(resourcesB) : Collections.emptyMap();
        this.unitsA = Objects.requireNonNull(unitsA, "unitsA не может быть null");
        this.unitsB = Objects.requireNonNull(unitsB, "unitsB не может быть null");
    }

    public int getTick() {
        return tick;
    }

    public Map<String, Integer> getResourcesA() {
        return resourcesA;
    }

    public Map<String, Integer> getResourcesB() {
        return resourcesB;
    }

    public UnitsSummary getUnitsA() {
        return unitsA;
    }

    public UnitsSummary getUnitsB() {
        return unitsB;
    }

    @Override
    public String toString() {
        return "GameStateView{tick=" + tick + 
               ", unitsA=" + unitsA.getTotalCount() + 
               ", unitsB=" + unitsB.getTotalCount() + '}';
    }

    /**
     * Сводка по юнитам (для упрощения не передаем полную информацию о каждом юните).
     */
    public static class UnitsSummary {
        private final int totalCount;
        private final Map<String, Integer> countsByType;

        public UnitsSummary(int totalCount, Map<String, Integer> countsByType) {
            this.totalCount = totalCount;
            this.countsByType = countsByType != null ? 
                Map.copyOf(countsByType) : Collections.emptyMap();
        }

        public int getTotalCount() {
            return totalCount;
        }

        public Map<String, Integer> getCountsByType() {
            return countsByType;
        }

        @Override
        public String toString() {
            return "UnitsSummary{total=" + totalCount + '}';
        }
    }
}

