package com.mycompany.rtsstand.core;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.*;

/**
 * Спецификация фракции.
 */
public class FactionSpec {
    private final String id;
    private final Map<String, Integer> startResources;
    private final List<String> startingEntities;
    private final Set<String> allowedEntities;
    private final Map<String, Double> statMultipliers;
    private final List<CustomUnitDef> customUnits;
    private final List<UnitModifier> unitModifiers;

    @JsonCreator
    public FactionSpec(
            @JsonProperty(value = "id", required = true) String id,
            @JsonProperty("startResources") Map<String, Integer> startResources,
            @JsonProperty("startingEntities") List<String> startingEntities,
            @JsonProperty("allowedEntities") Set<String> allowedEntities,
            @JsonProperty("statMultipliers") Map<String, Double> statMultipliers,
            @JsonProperty("customUnits") List<CustomUnitDef> customUnits,
            @JsonProperty("unitModifiers") List<UnitModifier> unitModifiers) {
        this.id = Objects.requireNonNull(id, "id не может быть null");
        this.startResources = startResources != null ? 
            Map.copyOf(startResources) : Collections.emptyMap();
        this.startingEntities = startingEntities != null ? 
            List.copyOf(startingEntities) : Collections.emptyList();
        this.allowedEntities = allowedEntities != null ? 
            Set.copyOf(allowedEntities) : Collections.emptySet();
        this.statMultipliers = statMultipliers != null ? 
            Map.copyOf(statMultipliers) : Collections.emptyMap();
        this.customUnits = customUnits != null ? 
            List.copyOf(customUnits) : Collections.emptyList();
        this.unitModifiers = unitModifiers != null ? 
            List.copyOf(unitModifiers) : Collections.emptyList();
        
        validate();
    }

    private void validate() {
        if (id.isBlank()) {
            throw new IllegalArgumentException("id не может быть пустым");
        }
        
        // Проверка, что ресурсы неотрицательные
        for (var entry : startResources.entrySet()) {
            if (entry.getValue() < 0) {
                throw new IllegalArgumentException(
                    "Ресурс " + entry.getKey() + " не может быть отрицательным");
            }
        }
        
        // Проверка, что множители положительные
        for (var entry : statMultipliers.entrySet()) {
            if (entry.getValue() <= 0) {
                throw new IllegalArgumentException(
                    "Множитель " + entry.getKey() + " должен быть положительным");
            }
        }
    }

    public String getId() {
        return id;
    }

    public Map<String, Integer> getStartResources() {
        return startResources;
    }

    public List<String> getStartingEntities() {
        return startingEntities;
    }

    public Set<String> getAllowedEntities() {
        return allowedEntities;
    }

    public Map<String, Double> getStatMultipliers() {
        return statMultipliers;
    }

    public List<CustomUnitDef> getCustomUnits() {
        return customUnits;
    }

    public List<UnitModifier> getUnitModifiers() {
        return unitModifiers;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        FactionSpec that = (FactionSpec) o;
        return id.equals(that.id) &&
                startResources.equals(that.startResources) &&
                startingEntities.equals(that.startingEntities) &&
                allowedEntities.equals(that.allowedEntities) &&
                statMultipliers.equals(that.statMultipliers) &&
                customUnits.equals(that.customUnits) &&
                unitModifiers.equals(that.unitModifiers);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id, startResources, startingEntities, 
                           allowedEntities, statMultipliers, customUnits, unitModifiers);
    }

    @Override
    public String toString() {
        return "FactionSpec{id='" + id + "', startingEntities=" + 
               startingEntities.size() + "}";
    }
}

