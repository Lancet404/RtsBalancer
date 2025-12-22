package com.mycompany.rtsstand.assets;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.dataformat.yaml.YAMLFactory;
import com.mycompany.rtsstand.core.FactionSpec;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.io.InputStream;
import java.util.*;

/**
 * Загрузчик профилей фракций из YAML файлов.
 * 
 * Фракция определяется:
 * - Стартовыми юнитами/зданиями
 * - Белым списком разрешенных юнитов
 * - Множителями характеристик
 */
public class FactionProfileLoader {
    private static final Logger log = LoggerFactory.getLogger(FactionProfileLoader.class);
    
    private final ObjectMapper yamlMapper = new ObjectMapper(new YAMLFactory());
    private final Map<String, FactionSpec> factions = new LinkedHashMap<>();
    
    /**
     * Создает загрузчик и загружает фракции из указанного пакета ресурсов.
     * 
     * @param resourcePath путь к ресурсам с фракциями (например, "factions/")
     */
    public FactionProfileLoader(String resourcePath) {
        loadFactions(resourcePath);
    }
    
    /**
     * Загружает фракции из classpath.
     */
    private void loadFactions(String resourcePath) {
        // Список известных файлов фракций
        String[] knownFactions = {
            "default",
            "rush",
            "macro",
            "turtle"
        };
        
        for (String factionId : knownFactions) {
            String factionPath = resourcePath + factionId + ".yaml";
            
            try (InputStream is = getClass().getClassLoader().getResourceAsStream(factionPath)) {
                if (is != null) {
                    FactionSpec faction = yamlMapper.readValue(is, FactionSpec.class);
                    factions.put(faction.getId(), faction);
                    log.info("Loaded faction: {} (starting units: {}, allowed: {})",
                            faction.getId(),
                            faction.getStartingEntities().size(),
                            faction.getAllowedEntities().size());
                } else {
                    log.debug("Faction file not found: {}", factionPath);
                }
            } catch (IOException e) {
                log.error("Failed to load faction from: {}", factionPath, e);
            } catch (IllegalArgumentException e) {
                log.error("Invalid faction spec in: {}", factionPath, e);
            }
        }
        
        if (factions.isEmpty()) {
            log.warn("No factions loaded from: {}", resourcePath);
        } else {
            log.info("Loaded {} factions: {}", factions.size(), getAvailableFactionIds());
        }
    }
    
    /**
     * Возвращает список ID всех доступных фракций.
     */
    public List<String> getAvailableFactionIds() {
        return new ArrayList<>(factions.keySet());
    }
    
    /**
     * Проверяет, существует ли фракция с данным ID.
     */
    public boolean hasFaction(String factionId) {
        return factions.containsKey(factionId);
    }
    
    /**
     * Возвращает спецификацию фракции по ID.
     * 
     * @throws IllegalArgumentException если фракция не найдена
     */
    public FactionSpec getFaction(String factionId) {
        if (!hasFaction(factionId)) {
            throw new IllegalArgumentException(
                "Faction not found: " + factionId + ". Available: " + getAvailableFactionIds());
        }
        return factions.get(factionId);
    }
    
    /**
     * Валидирует список фракций из спецификации.
     * 
     * @throws IllegalArgumentException если хотя бы одна фракция не найдена
     */
    public void validateFactions(List<String> factionIds) {
        List<String> missing = new ArrayList<>();
        
        for (String factionId : factionIds) {
            if (!hasFaction(factionId)) {
                missing.add(factionId);
            }
        }
        
        if (!missing.isEmpty()) {
            throw new IllegalArgumentException(
                "Factions not found: " + missing + ". Available: " + getAvailableFactionIds());
        }
    }
    
    /**
     * Возвращает количество загруженных фракций.
     */
    public int getFactionCount() {
        return factions.size();
    }
    
    /**
     * Возвращает все фракции как map.
     */
    public Map<String, FactionSpec> getAllFactions() {
        return Collections.unmodifiableMap(factions);
    }
}


