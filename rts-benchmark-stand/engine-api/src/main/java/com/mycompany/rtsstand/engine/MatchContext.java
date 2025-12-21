package com.mycompany.rtsstand.engine;

import java.util.Collections;
import java.util.Map;
import java.util.Objects;

/**
 * Контекст матча - неизменяемое описание параметров игры.
 */
public class MatchContext {
    private final String mapId;
    private final String unitSetId;
    private final String factionA;
    private final String factionB;
    private final Map<String, Object> rules;
    private final long seed;

    public MatchContext(
            String mapId,
            String unitSetId,
            String factionA,
            String factionB,
            Map<String, Object> rules,
            long seed) {
        this.mapId = Objects.requireNonNull(mapId, "mapId не может быть null");
        this.unitSetId = Objects.requireNonNull(unitSetId, "unitSetId не может быть null");
        this.factionA = Objects.requireNonNull(factionA, "factionA не может быть null");
        this.factionB = Objects.requireNonNull(factionB, "factionB не может быть null");
        this.rules = rules != null ? Map.copyOf(rules) : Collections.emptyMap();
        this.seed = seed;
    }

    public String getMapId() {
        return mapId;
    }

    public String getUnitSetId() {
        return unitSetId;
    }

    public String getFactionA() {
        return factionA;
    }

    public String getFactionB() {
        return factionB;
    }

    public Map<String, Object> getRules() {
        return rules;
    }

    public long getSeed() {
        return seed;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        MatchContext that = (MatchContext) o;
        return seed == that.seed &&
                mapId.equals(that.mapId) &&
                unitSetId.equals(that.unitSetId) &&
                factionA.equals(that.factionA) &&
                factionB.equals(that.factionB) &&
                rules.equals(that.rules);
    }

    @Override
    public int hashCode() {
        return Objects.hash(mapId, unitSetId, factionA, factionB, rules, seed);
    }

    @Override
    public String toString() {
        return "MatchContext{" +
               "mapId='" + mapId + '\'' +
               ", factionA='" + factionA + '\'' +
               ", factionB='" + factionB + '\'' +
               ", seed=" + seed +
               '}';
    }
}

