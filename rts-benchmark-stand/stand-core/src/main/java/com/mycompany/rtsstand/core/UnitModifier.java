package com.mycompany.rtsstand.core;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.*;

/**
 * Модификатор для базового типа юнита.
 * 
 * Позволяет изменить характеристики базового типа юнита microRTS,
 * сохраняя совместимость с AI.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public class UnitModifier {
    private final String baseType;  // Worker, Base, Barracks, Light, Heavy, Ranged
    private final Double costMultiplier;
    private final Double hpMultiplier;
    private final Double damageMultiplier;
    private final Double speedMultiplier;  // влияет на moveTime, attackTime, etc
    private final Double rangeMultiplier;
    private final Double harvestMultiplier;
    private final Integer sightRadiusBonus;

    @JsonCreator
    public UnitModifier(
            @JsonProperty(value = "baseType", required = true) String baseType,
            @JsonProperty("costMultiplier") Double costMultiplier,
            @JsonProperty("hpMultiplier") Double hpMultiplier,
            @JsonProperty("damageMultiplier") Double damageMultiplier,
            @JsonProperty("speedMultiplier") Double speedMultiplier,
            @JsonProperty("rangeMultiplier") Double rangeMultiplier,
            @JsonProperty("harvestMultiplier") Double harvestMultiplier,
            @JsonProperty("sightRadiusBonus") Integer sightRadiusBonus) {
        this.baseType = Objects.requireNonNull(baseType, "baseType не может быть null");
        this.costMultiplier = costMultiplier != null ? costMultiplier : 1.0;
        this.hpMultiplier = hpMultiplier != null ? hpMultiplier : 1.0;
        this.damageMultiplier = damageMultiplier != null ? damageMultiplier : 1.0;
        this.speedMultiplier = speedMultiplier != null ? speedMultiplier : 1.0;
        this.rangeMultiplier = rangeMultiplier != null ? rangeMultiplier : 1.0;
        this.harvestMultiplier = harvestMultiplier != null ? harvestMultiplier : 1.0;
        this.sightRadiusBonus = sightRadiusBonus != null ? sightRadiusBonus : 0;
        
        validate();
    }

    private void validate() {
        if (baseType.isBlank()) {
            throw new IllegalArgumentException("baseType не может быть пустым");
        }
        if (costMultiplier <= 0 || hpMultiplier <= 0 || damageMultiplier <= 0 || 
            speedMultiplier <= 0 || rangeMultiplier <= 0 || harvestMultiplier <= 0) {
            throw new IllegalArgumentException("Все множители должны быть положительными");
        }
    }

    // Getters
    public String getBaseType() { return baseType; }
    public double getCostMultiplier() { return costMultiplier; }
    public double getHpMultiplier() { return hpMultiplier; }
    public double getDamageMultiplier() { return damageMultiplier; }
    public double getSpeedMultiplier() { return speedMultiplier; }
    public double getRangeMultiplier() { return rangeMultiplier; }
    public double getHarvestMultiplier() { return harvestMultiplier; }
    public int getSightRadiusBonus() { return sightRadiusBonus; }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        UnitModifier that = (UnitModifier) o;
        return baseType.equals(that.baseType);
    }

    @Override
    public int hashCode() {
        return Objects.hash(baseType);
    }

    @Override
    public String toString() {
        return "UnitModifier{baseType='" + baseType + 
               "', cost=" + String.format("%.1fx", costMultiplier) +
               ", hp=" + String.format("%.1fx", hpMultiplier) +
               ", damage=" + String.format("%.1fx", damageMultiplier) + "}";
    }
}

