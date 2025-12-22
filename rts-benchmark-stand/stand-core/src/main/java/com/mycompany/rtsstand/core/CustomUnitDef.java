package com.mycompany.rtsstand.core;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.*;

/**
 * Определение кастомного юнита для фракции.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public class CustomUnitDef {
    private final String name;
    private final int cost;
    private final int hp;
    private final int minDamage;
    private final int maxDamage;
    private final int attackRange;
    private final int produceTime;
    private final int moveTime;
    private final int attackTime;
    private final int harvestTime;
    private final int returnTime;
    private final int harvestAmount;
    private final int sightRadius;
    private final boolean isResource;
    private final boolean isStockpile;
    private final boolean canHarvest;
    private final boolean canMove;
    private final boolean canAttack;
    private final List<String> produces;
    private final List<String> producedBy;

    @JsonCreator
    public CustomUnitDef(
            @JsonProperty(value = "name", required = true) String name,
            @JsonProperty("cost") Integer cost,
            @JsonProperty("hp") Integer hp,
            @JsonProperty("minDamage") Integer minDamage,
            @JsonProperty("maxDamage") Integer maxDamage,
            @JsonProperty("attackRange") Integer attackRange,
            @JsonProperty("produceTime") Integer produceTime,
            @JsonProperty("moveTime") Integer moveTime,
            @JsonProperty("attackTime") Integer attackTime,
            @JsonProperty("harvestTime") Integer harvestTime,
            @JsonProperty("returnTime") Integer returnTime,
            @JsonProperty("harvestAmount") Integer harvestAmount,
            @JsonProperty("sightRadius") Integer sightRadius,
            @JsonProperty("isResource") Boolean isResource,
            @JsonProperty("isStockpile") Boolean isStockpile,
            @JsonProperty("canHarvest") Boolean canHarvest,
            @JsonProperty("canMove") Boolean canMove,
            @JsonProperty("canAttack") Boolean canAttack,
            @JsonProperty("produces") List<String> produces,
            @JsonProperty("producedBy") List<String> producedBy) {
        this.name = Objects.requireNonNull(name, "name не может быть null");
        this.cost = cost != null ? cost : 1;
        this.hp = hp != null ? hp : 1;
        this.minDamage = minDamage != null ? minDamage : 1;
        this.maxDamage = maxDamage != null ? maxDamage : 1;
        this.attackRange = attackRange != null ? attackRange : 1;
        this.produceTime = produceTime != null ? produceTime : 10;
        this.moveTime = moveTime != null ? moveTime : 10;
        this.attackTime = attackTime != null ? attackTime : 10;
        this.harvestTime = harvestTime != null ? harvestTime : 10;
        this.returnTime = returnTime != null ? returnTime : 10;
        this.harvestAmount = harvestAmount != null ? harvestAmount : 1;
        this.sightRadius = sightRadius != null ? sightRadius : 4;
        this.isResource = isResource != null ? isResource : false;
        this.isStockpile = isStockpile != null ? isStockpile : false;
        this.canHarvest = canHarvest != null ? canHarvest : false;
        this.canMove = canMove != null ? canMove : true;
        this.canAttack = canAttack != null ? canAttack : true;
        this.produces = produces != null ? List.copyOf(produces) : Collections.emptyList();
        this.producedBy = producedBy != null ? List.copyOf(producedBy) : Collections.emptyList();

        validate();
    }

    private void validate() {
        if (name.isBlank()) {
            throw new IllegalArgumentException("name не может быть пустым");
        }
        if (cost < 0) {
            throw new IllegalArgumentException("cost не может быть отрицательным");
        }
        if (hp <= 0) {
            throw new IllegalArgumentException("hp должен быть положительным");
        }
        if (minDamage < 0 || maxDamage < 0) {
            throw new IllegalArgumentException("damage не может быть отрицательным");
        }
        if (minDamage > maxDamage) {
            throw new IllegalArgumentException("minDamage не может быть больше maxDamage");
        }
    }

    // Getters
    public String getName() { return name; }
    public int getCost() { return cost; }
    public int getHp() { return hp; }
    public int getMinDamage() { return minDamage; }
    public int getMaxDamage() { return maxDamage; }
    public int getAttackRange() { return attackRange; }
    public int getProduceTime() { return produceTime; }
    public int getMoveTime() { return moveTime; }
    public int getAttackTime() { return attackTime; }
    public int getHarvestTime() { return harvestTime; }
    public int getReturnTime() { return returnTime; }
    public int getHarvestAmount() { return harvestAmount; }
    public int getSightRadius() { return sightRadius; }
    public boolean isResource() { return isResource; }
    public boolean isStockpile() { return isStockpile; }
    public boolean canHarvest() { return canHarvest; }
    public boolean canMove() { return canMove; }
    public boolean canAttack() { return canAttack; }
    public List<String> getProduces() { return produces; }
    public List<String> getProducedBy() { return producedBy; }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        CustomUnitDef that = (CustomUnitDef) o;
        return name.equals(that.name);
    }

    @Override
    public int hashCode() {
        return Objects.hash(name);
    }

    @Override
    public String toString() {
        return "CustomUnitDef{name='" + name + "', hp=" + hp + 
               ", damage=" + minDamage + "-" + maxDamage + "}";
    }
}

