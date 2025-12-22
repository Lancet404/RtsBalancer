package com.mycompany.rtsstand.engine.microrts;

import com.mycompany.rtsstand.core.FactionSpec;
import com.mycompany.rtsstand.core.UnitModifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import rts.units.UnitType;
import rts.units.UnitTypeTable;

import java.util.*;

/**
 * Строит гибридный UnitTypeTable с модифицированными типами для фракций.
 * 
 * Для каждой фракции создает копии базовых типов с примененными модификаторами.
 * Сохраняет совместимость с AI, которые работают с базовыми типами.
 */
public class FactionUnitTypeTableBuilder {
    private static final Logger log = LoggerFactory.getLogger(FactionUnitTypeTableBuilder.class);
    
    /**
     * Создает гибридный UnitTypeTable для двух фракций.
     * 
     * Структура:
     * - Базовые типы microRTS (без префикса) - используются для нейтральных объектов (Resource)
     * - Типы игрока 0 с префиксом factionA (например, "Rush_Worker")
     * - Типы игрока 1 с префиксом factionB (например, "Macro_Worker")
     * 
     * @param baseUtt базовая таблица типов microRTS
     * @param factionA фракция игрока 0
     * @param factionB фракция игрока 1
     * @return гибридная таблица с типами всех фракций
     */
    public static UnitTypeTable buildHybridTable(
            UnitTypeTable baseUtt,
            FactionSpec factionA,
            FactionSpec factionB) {
        
        log.info("Создание гибридного UnitTypeTable для фракций {} и {}", 
                factionA.getId(), factionB.getId());
        
        // Создаем пустую таблицу
        UnitTypeTable hybridUtt = new UnitTypeTable(
                UnitTypeTable.EMPTY_TYPE_TABLE,
                baseUtt.getMoveConflictResolutionStrategy());
        
        // Карты модификаторов для быстрого доступа
        Map<String, UnitModifier> modifiersA = buildModifierMap(factionA);
        Map<String, UnitModifier> modifiersB = buildModifierMap(factionB);
        
        // Сначала добавляем базовые типы (для нейтральных объектов)
        for (UnitType baseType : baseUtt.getUnitTypes()) {
            UnitType cloned = cloneUnitType(baseType, null);
            hybridUtt.addUnitType(cloned);
        }
        
        // Добавляем модифицированные типы для фракции A
        for (UnitType baseType : baseUtt.getUnitTypes()) {
            if (baseType.name.equals("Resource")) continue; // Resource общий
            
            UnitModifier modifier = modifiersA.get(baseType.name);
            UnitType factionType = cloneUnitType(baseType, modifier);
            factionType.name = factionA.getId() + "_" + baseType.name;
            hybridUtt.addUnitType(factionType);
            
            log.debug("  Фракция {}: {} (hp={}, cost={})", 
                    factionA.getId(), factionType.name, factionType.hp, factionType.cost);
        }
        
        // Добавляем модифицированные типы для фракции B
        for (UnitType baseType : baseUtt.getUnitTypes()) {
            if (baseType.name.equals("Resource")) continue;
            
            UnitModifier modifier = modifiersB.get(baseType.name);
            UnitType factionType = cloneUnitType(baseType, modifier);
            factionType.name = factionB.getId() + "_" + baseType.name;
            hybridUtt.addUnitType(factionType);
            
            log.debug("  Фракция {}: {} (hp={}, cost={})", 
                    factionB.getId(), factionType.name, factionType.hp, factionType.cost);
        }
        
        // Настраиваем производственные связи для каждой фракции
        setupProductionChains(hybridUtt, factionA.getId());
        setupProductionChains(hybridUtt, factionB.getId());
        
        log.info("Гибридный UnitTypeTable создан: {} типов", hybridUtt.getUnitTypes().size());
        return hybridUtt;
    }
    
    /**
     * Создает карту модификаторов из спецификации фракции.
     */
    private static Map<String, UnitModifier> buildModifierMap(FactionSpec faction) {
        Map<String, UnitModifier> map = new HashMap<>();
        for (UnitModifier modifier : faction.getUnitModifiers()) {
            map.put(modifier.getBaseType(), modifier);
        }
        return map;
    }
    
    /**
     * Клонирует тип юнита и применяет модификатор (если есть).
     */
    private static UnitType cloneUnitType(UnitType base, UnitModifier modifier) {
        UnitType cloned = new UnitType();
        
        cloned.ID = base.ID;
        cloned.name = base.name;
        cloned.isResource = base.isResource;
        cloned.isStockpile = base.isStockpile;
        cloned.canHarvest = base.canHarvest;
        cloned.canMove = base.canMove;
        cloned.canAttack = base.canAttack;
        
        // Применяем модификаторы или копируем базовые значения
        if (modifier != null) {
            cloned.cost = (int) Math.max(1, base.cost * modifier.getCostMultiplier());
            cloned.hp = (int) Math.max(1, base.hp * modifier.getHpMultiplier());
            cloned.minDamage = (int) Math.max(0, base.minDamage * modifier.getDamageMultiplier());
            cloned.maxDamage = (int) Math.max(0, base.maxDamage * modifier.getDamageMultiplier());
            cloned.attackRange = (int) Math.max(1, base.attackRange * modifier.getRangeMultiplier());
            cloned.sightRadius = base.sightRadius + modifier.getSightRadiusBonus();
            
            // Speedmultiplier влияет обратно пропорционально на время
            double speedInv = 1.0 / modifier.getSpeedMultiplier();
            cloned.produceTime = (int) Math.max(1, base.produceTime * speedInv);
            cloned.moveTime = (int) Math.max(1, base.moveTime * speedInv);
            cloned.attackTime = (int) Math.max(1, base.attackTime * speedInv);
            cloned.harvestTime = (int) Math.max(1, base.harvestTime / modifier.getHarvestMultiplier());
            cloned.returnTime = (int) Math.max(1, base.returnTime * speedInv);
            cloned.harvestAmount = (int) Math.max(1, base.harvestAmount * modifier.getHarvestMultiplier());
        } else {
            cloned.cost = base.cost;
            cloned.hp = base.hp;
            cloned.minDamage = base.minDamage;
            cloned.maxDamage = base.maxDamage;
            cloned.attackRange = base.attackRange;
            cloned.produceTime = base.produceTime;
            cloned.moveTime = base.moveTime;
            cloned.attackTime = base.attackTime;
            cloned.harvestTime = base.harvestTime;
            cloned.returnTime = base.returnTime;
            cloned.harvestAmount = base.harvestAmount;
            cloned.sightRadius = base.sightRadius;
        }
        
        return cloned;
    }
    
    /**
     * Настраивает производственные связи для фракции.
     * 
     * Например: Rush_Worker может производить Rush_Base и Rush_Barracks
     */
    private static void setupProductionChains(UnitTypeTable utt, String factionId) {
        UnitType worker = utt.getUnitType(factionId + "_Worker");
        UnitType base = utt.getUnitType(factionId + "_Base");
        UnitType barracks = utt.getUnitType(factionId + "_Barracks");
        UnitType light = utt.getUnitType(factionId + "_Light");
        UnitType heavy = utt.getUnitType(factionId + "_Heavy");
        UnitType ranged = utt.getUnitType(factionId + "_Ranged");
        
        if (worker != null && base != null) {
            worker.produces(base);
        }
        if (worker != null && barracks != null) {
            worker.produces(barracks);
        }
        if (base != null && worker != null) {
            base.produces(worker);
        }
        if (barracks != null) {
            if (light != null) barracks.produces(light);
            if (heavy != null) barracks.produces(heavy);
            if (ranged != null) barracks.produces(ranged);
        }
    }
    
    /**
     * Возвращает маппинг базовых типов на типы фракции для игрока.
     * 
     * Например: "Worker" -> "Rush_Worker" для игрока с фракцией Rush
     */
    public static Map<String, String> getFactionTypeMapping(String factionId, UnitTypeTable utt) {
        Map<String, String> mapping = new HashMap<>();
        
        for (UnitType type : utt.getUnitTypes()) {
            if (type.name.startsWith(factionId + "_")) {
                String baseName = type.name.substring(factionId.length() + 1);
                mapping.put(baseName, type.name);
            }
        }
        
        // Resource общий
        mapping.put("Resource", "Resource");
        
        return mapping;
    }
}
