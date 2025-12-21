package com.mycompany.rtsstand.core;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.Collections;
import java.util.Map;
import java.util.Objects;

/**
 * Спецификация отдельного матча.
 */
public class MatchSpec {
    private final String matchId;
    private final String mapId;
    private final String unitSetId;
    private final String factionA;
    private final String factionB;
    private final String botA;
    private final String botB;
    private final long seed;
    private final Map<String, Object> rules;

    @JsonCreator
    public MatchSpec(
            @JsonProperty(value = "matchId", required = true) String matchId,
            @JsonProperty(value = "mapId", required = true) String mapId,
            @JsonProperty(value = "unitSetId", required = true) String unitSetId,
            @JsonProperty(value = "factionA", required = true) String factionA,
            @JsonProperty(value = "factionB", required = true) String factionB,
            @JsonProperty(value = "botA", required = true) String botA,
            @JsonProperty(value = "botB", required = true) String botB,
            @JsonProperty(value = "seed", required = true) long seed,
            @JsonProperty("rules") Map<String, Object> rules) {
        this.matchId = Objects.requireNonNull(matchId, "matchId не может быть null");
        this.mapId = Objects.requireNonNull(mapId, "mapId не может быть null");
        this.unitSetId = Objects.requireNonNull(unitSetId, "unitSetId не может быть null");
        this.factionA = Objects.requireNonNull(factionA, "factionA не может быть null");
        this.factionB = Objects.requireNonNull(factionB, "factionB не может быть null");
        this.botA = Objects.requireNonNull(botA, "botA не может быть null");
        this.botB = Objects.requireNonNull(botB, "botB не может быть null");
        this.seed = seed;
        this.rules = rules != null ? Map.copyOf(rules) : Collections.emptyMap();
        
        validate();
    }

    private void validate() {
        if (matchId.isBlank()) {
            throw new IllegalArgumentException("matchId не может быть пустым");
        }
        if (mapId.isBlank()) {
            throw new IllegalArgumentException("mapId не может быть пустым");
        }
        if (unitSetId.isBlank()) {
            throw new IllegalArgumentException("unitSetId не может быть пустым");
        }
    }

    public String getMatchId() {
        return matchId;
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

    public String getBotA() {
        return botA;
    }

    public String getBotB() {
        return botB;
    }

    public long getSeed() {
        return seed;
    }

    public Map<String, Object> getRules() {
        return rules;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        MatchSpec that = (MatchSpec) o;
        return seed == that.seed &&
                matchId.equals(that.matchId) &&
                mapId.equals(that.mapId) &&
                unitSetId.equals(that.unitSetId) &&
                factionA.equals(that.factionA) &&
                factionB.equals(that.factionB) &&
                botA.equals(that.botA) &&
                botB.equals(that.botB) &&
                rules.equals(that.rules);
    }

    @Override
    public int hashCode() {
        return Objects.hash(matchId, mapId, unitSetId, factionA, factionB, 
                           botA, botB, seed, rules);
    }

    @Override
    public String toString() {
        return "MatchSpec{matchId='" + matchId + "', " +
               botA + " vs " + botB + ", seed=" + seed + "}";
    }
}

