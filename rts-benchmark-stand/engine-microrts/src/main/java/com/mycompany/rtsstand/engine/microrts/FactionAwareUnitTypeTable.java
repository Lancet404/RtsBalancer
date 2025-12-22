package com.mycompany.rtsstand.engine.microrts;

import rts.units.UnitType;
import rts.units.UnitTypeTable;

import java.util.List;

/**
 * Обертка над UnitTypeTable которая перенаправляет запросы типов
 * на фракционные версии.
 * 
 * Например, когда AI запрашивает "Worker", эта обертка вернет "Rush_Worker"
 * для фракции Rush.
 * 
 * Это позволяет стандартным AI работать с модифицированными типами фракций
 * без изменения их кода.
 */
public class FactionAwareUnitTypeTable extends UnitTypeTable {
    private final UnitTypeTable baseTable;
    private final String factionPrefix;
    private final int player;
    
    public FactionAwareUnitTypeTable(UnitTypeTable baseTable, String factionId, int player) {
        super(EMPTY_TYPE_TABLE, baseTable.getMoveConflictResolutionStrategy());
        this.baseTable = baseTable;
        this.factionPrefix = factionId + "_";
        this.player = player;
    }
    
    @Override
    public UnitType getUnitType(String name) {
        // Если запрашивается базовый тип, пытаемся найти фракционную версию
        if (!name.contains("_") && !name.equals("Resource")) {
            String factionName = factionPrefix + name;
            UnitType factionType = baseTable.getUnitType(factionName);
            if (factionType != null) {
                return factionType;
            }
        }
        
        // Иначе возвращаем из базовой таблицы
        return baseTable.getUnitType(name);
    }
    
    @Override
    public UnitType getUnitType(int ID) {
        return baseTable.getUnitType(ID);
    }
    
    @Override
    public List<UnitType> getUnitTypes() {
        return baseTable.getUnitTypes();
    }
    
    @Override
    public int getMoveConflictResolutionStrategy() {
        return baseTable.getMoveConflictResolutionStrategy();
    }
}

