package com.mycompany.rtsstand.core;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.Collections;
import java.util.List;
import java.util.Objects;

/**
 * Результат матча.
 */
public class MatchResult {
    private final String matchId;
    private final Winner winner;
    private final int ticks;
    private final EndReason endReason;
    private final MatchStats stats;
    private final List<String> errors;

    @JsonCreator
    public MatchResult(
            @JsonProperty(value = "matchId", required = true) String matchId,
            @JsonProperty(value = "winner", required = true) Winner winner,
            @JsonProperty(value = "ticks", required = true) int ticks,
            @JsonProperty(value = "endReason", required = true) EndReason endReason,
            @JsonProperty(value = "stats", required = true) MatchStats stats,
            @JsonProperty("errors") List<String> errors) {
        this.matchId = Objects.requireNonNull(matchId, "matchId не может быть null");
        this.winner = Objects.requireNonNull(winner, "winner не может быть null");
        this.ticks = ticks;
        this.endReason = Objects.requireNonNull(endReason, "endReason не может быть null");
        this.stats = Objects.requireNonNull(stats, "stats не может быть null");
        this.errors = errors != null ? List.copyOf(errors) : Collections.emptyList();
        
        validate();
    }

    private void validate() {
        if (matchId.isBlank()) {
            throw new IllegalArgumentException("matchId не может быть пустым");
        }
        if (ticks < 0) {
            throw new IllegalArgumentException("ticks не может быть отрицательным");
        }
    }

    public String getMatchId() {
        return matchId;
    }

    public Winner getWinner() {
        return winner;
    }

    public int getTicks() {
        return ticks;
    }

    public EndReason getEndReason() {
        return endReason;
    }

    public MatchStats getStats() {
        return stats;
    }

    public List<String> getErrors() {
        return errors;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        MatchResult that = (MatchResult) o;
        return ticks == that.ticks &&
                matchId.equals(that.matchId) &&
                winner == that.winner &&
                endReason == that.endReason &&
                stats.equals(that.stats) &&
                errors.equals(that.errors);
    }

    @Override
    public int hashCode() {
        return Objects.hash(matchId, winner, ticks, endReason, stats, errors);
    }

    @Override
    public String toString() {
        return "MatchResult{matchId='" + matchId + "', winner=" + winner + 
               ", ticks=" + ticks + ", endReason=" + endReason + "}";
    }

    /**
     * Статистика матча.
     */
    public static class MatchStats {
        private final int resourcesA;
        private final int resourcesB;
        private final int unitCountA;
        private final int unitCountB;
        private final int killsA;
        private final int killsB;
        private final int actionsA;
        private final int actionsB;

        @JsonCreator
        public MatchStats(
                @JsonProperty("resourcesA") Integer resourcesA,
                @JsonProperty("resourcesB") Integer resourcesB,
                @JsonProperty("unitCountA") Integer unitCountA,
                @JsonProperty("unitCountB") Integer unitCountB,
                @JsonProperty("killsA") Integer killsA,
                @JsonProperty("killsB") Integer killsB,
                @JsonProperty("actionsA") Integer actionsA,
                @JsonProperty("actionsB") Integer actionsB) {
            this.resourcesA = resourcesA != null ? resourcesA : 0;
            this.resourcesB = resourcesB != null ? resourcesB : 0;
            this.unitCountA = unitCountA != null ? unitCountA : 0;
            this.unitCountB = unitCountB != null ? unitCountB : 0;
            this.killsA = killsA != null ? killsA : 0;
            this.killsB = killsB != null ? killsB : 0;
            this.actionsA = actionsA != null ? actionsA : 0;
            this.actionsB = actionsB != null ? actionsB : 0;
        }

        public int getResourcesA() {
            return resourcesA;
        }

        public int getResourcesB() {
            return resourcesB;
        }

        public int getUnitCountA() {
            return unitCountA;
        }

        public int getUnitCountB() {
            return unitCountB;
        }

        public int getKillsA() {
            return killsA;
        }

        public int getKillsB() {
            return killsB;
        }

        public int getActionsA() {
            return actionsA;
        }

        public int getActionsB() {
            return actionsB;
        }

        @Override
        public boolean equals(Object o) {
            if (this == o) return true;
            if (o == null || getClass() != o.getClass()) return false;
            MatchStats that = (MatchStats) o;
            return resourcesA == that.resourcesA &&
                    resourcesB == that.resourcesB &&
                    unitCountA == that.unitCountA &&
                    unitCountB == that.unitCountB &&
                    killsA == that.killsA &&
                    killsB == that.killsB &&
                    actionsA == that.actionsA &&
                    actionsB == that.actionsB;
        }

        @Override
        public int hashCode() {
            return Objects.hash(resourcesA, resourcesB, unitCountA, unitCountB,
                              killsA, killsB, actionsA, actionsB);
        }
    }
}

