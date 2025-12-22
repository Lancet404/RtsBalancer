package com.mycompany.rtsstand.assets;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.*;

/**
 * Загрузчик наборов юнитов (UnitTypeTable) для RTS движков.
 * 
 * Для microRTS предоставляет доступ к различным версиям UnitTypeTable.
 */
public class UnitSetLoader {
    private static final Logger log = LoggerFactory.getLogger(UnitSetLoader.class);
    
    // Известные версии UnitTypeTable для microRTS
    public static final String DEFAULT = "default";
    public static final String ORIGINAL_FINETUNED = "original_finetuned";
    public static final String ORIGINAL_NOATTACK = "original_noattack";
    
    private final Map<String, UnitSetDescriptor> unitSets = new LinkedHashMap<>();
    
    /**
     * Дескриптор набора юнитов.
     */
    public static class UnitSetDescriptor {
        private final String id;
        private final String name;
        private final String description;
        private final Integer versionCode; // Для microRTS UnitTypeTable версии
        
        public UnitSetDescriptor(String id, String name, String description, Integer versionCode) {
            this.id = id;
            this.name = name;
            this.description = description;
            this.versionCode = versionCode;
        }
        
        public String getId() {
            return id;
        }
        
        public String getName() {
            return name;
        }
        
        public String getDescription() {
            return description;
        }
        
        public Integer getVersionCode() {
            return versionCode;
        }
    }
    
    public UnitSetLoader() {
        loadUnitSets();
    }
    
    /**
     * Загружает известные наборы юнитов.
     */
    private void loadUnitSets() {
        // microRTS default UnitTypeTable
        unitSets.put(DEFAULT, new UnitSetDescriptor(
            DEFAULT,
            "Default",
            "Default microRTS unit type table",
            null // По умолчанию конструктор без версии
        ));
        
        // microRTS UnitTypeTable.VERSION_ORIGINAL_FINETUNED (версия 2)
        unitSets.put(ORIGINAL_FINETUNED, new UnitSetDescriptor(
            ORIGINAL_FINETUNED,
            "Original Finetuned",
            "Finetuned version of original microRTS units",
            2
        ));
        
        // microRTS UnitTypeTable.VERSION_ORIGINAL_NOATTACK (версия 3)
        unitSets.put(ORIGINAL_NOATTACK, new UnitSetDescriptor(
            ORIGINAL_NOATTACK,
            "Original No Attack",
            "Original units without attack capabilities",
            3
        ));
        
        log.info("Loaded {} unit sets", unitSets.size());
    }
    
    /**
     * Возвращает список ID всех доступных наборов юнитов.
     */
    public List<String> getAvailableUnitSetIds() {
        return new ArrayList<>(unitSets.keySet());
    }
    
    /**
     * Проверяет, существует ли набор юнитов с данным ID.
     */
    public boolean hasUnitSet(String unitSetId) {
        return unitSets.containsKey(unitSetId);
    }
    
    /**
     * Возвращает дескриптор набора юнитов по ID.
     * 
     * @throws IllegalArgumentException если набор не найден
     */
    public UnitSetDescriptor getUnitSet(String unitSetId) {
        if (!hasUnitSet(unitSetId)) {
            throw new IllegalArgumentException(
                "Unit set not found: " + unitSetId + ". Available: " + getAvailableUnitSetIds());
        }
        return unitSets.get(unitSetId);
    }
    
    /**
     * Валидирует ID набора юнитов.
     * 
     * @throws IllegalArgumentException если набор не найден
     */
    public void validateUnitSet(String unitSetId) {
        if (!hasUnitSet(unitSetId)) {
            throw new IllegalArgumentException(
                "Unit set not found: " + unitSetId + ". Available: " + getAvailableUnitSetIds());
        }
    }
    
    /**
     * Возвращает количество доступных наборов юнитов.
     */
    public int getUnitSetCount() {
        return unitSets.size();
    }
}


