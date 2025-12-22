package com.mycompany.rtsstand.assets;

import com.mycompany.rtsstand.core.FactionSpec;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit тесты для загрузчика фракций.
 */
class FactionProfileLoaderTest {
    
    @Test
    void testLoadFactions() {
        FactionProfileLoader loader = new FactionProfileLoader("factions/");
        
        // Должны загрузиться все 3 фракции (rush, macro, turtle)
        assertEquals(3, loader.getFactionCount());
        
        List<String> factionIds = loader.getAvailableFactionIds();
        assertTrue(factionIds.contains("rush"));
        assertTrue(factionIds.contains("macro"));
        assertTrue(factionIds.contains("turtle"));
    }
    
    @Test
    void testGetFaction() {
        FactionProfileLoader loader = new FactionProfileLoader("factions/");
        
        FactionSpec rush = loader.getFaction("rush");
        assertEquals("rush", rush.getId());
        assertEquals(2, rush.getStartingEntities().size()); // Base + Worker
        assertEquals(5, rush.getAllowedEntities().size());
        
        FactionSpec macro = loader.getFaction("macro");
        assertEquals(3, macro.getStartingEntities().size()); // Base + 2 Workers
        
        FactionSpec turtle = loader.getFaction("turtle");
        assertEquals(2, turtle.getStartingEntities().size()); // Base + Worker
    }
    
    @Test
    void testFactionsDiffer() {
        FactionProfileLoader loader = new FactionProfileLoader("factions/");
        
        FactionSpec rush = loader.getFaction("rush");
        FactionSpec macro = loader.getFaction("macro");
        FactionSpec turtle = loader.getFaction("turtle");
        
        // Проверяем, что фракции различаются по стартовым ресурсам
        assertNotEquals(rush.getStartResources(), macro.getStartResources());
        assertNotEquals(rush.getStartResources(), turtle.getStartResources());
        
        // Проверяем, что у каждой фракции есть модификаторы юнитов
        assertFalse(rush.getUnitModifiers().isEmpty());
        assertFalse(macro.getUnitModifiers().isEmpty());
        assertFalse(turtle.getUnitModifiers().isEmpty());
        
        // Проверяем, что модификаторы реально различаются (например, для Base)
        double rushBaseHp = rush.getUnitModifiers().stream()
                .filter(m -> "Base".equals(m.getBaseType()))
                .findFirst().orElseThrow().getHpMultiplier();
        double macroBaseHp = macro.getUnitModifiers().stream()
                .filter(m -> "Base".equals(m.getBaseType()))
                .findFirst().orElseThrow().getHpMultiplier();
        double turtleBaseHp = turtle.getUnitModifiers().stream()
                .filter(m -> "Base".equals(m.getBaseType()))
                .findFirst().orElseThrow().getHpMultiplier();
        
        assertNotEquals(rushBaseHp, macroBaseHp);
        assertNotEquals(rushBaseHp, turtleBaseHp);
    }
    
    @Test
    void testValidateFactions() {
        FactionProfileLoader loader = new FactionProfileLoader("factions/");
        
        // Валидные фракции
        assertDoesNotThrow(() -> 
            loader.validateFactions(List.of("rush", "macro", "turtle")));
        
        // Невалидная фракция
        assertThrows(IllegalArgumentException.class, () -> 
            loader.validateFactions(List.of("unknown")));
    }
    
    @Test
    void testMissingFaction() {
        FactionProfileLoader loader = new FactionProfileLoader("factions/");
        
        assertThrows(IllegalArgumentException.class, () -> 
            loader.getFaction("nonexistent"));
    }
}

