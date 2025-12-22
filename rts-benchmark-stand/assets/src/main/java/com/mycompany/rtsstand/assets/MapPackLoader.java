package com.mycompany.rtsstand.assets;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.io.InputStream;
import java.net.URL;
import java.util.*;

/**
 * Загрузчик пакетов карт для RTS движков.
 * 
 * Сканирует classpath в поисках карт (*.xml) и предоставляет их список.
 */
public class MapPackLoader {
    private static final Logger log = LoggerFactory.getLogger(MapPackLoader.class);
    
    private final Map<String, String> availableMaps = new LinkedHashMap<>();
    
    /**
     * Создает загрузчик и сканирует карты в указанном пакете ресурсов.
     * 
     * @param resourcePath путь к ресурсам с картами (например, "maps/")
     */
    public MapPackLoader(String resourcePath) {
        loadMaps(resourcePath);
    }
    
    /**
     * Загружает список доступных карт из classpath.
     */
    private void loadMaps(String resourcePath) {
        try {
            // Получаем URL ресурса
            Enumeration<URL> resources = getClass().getClassLoader().getResources(resourcePath);
            
            int loaded = 0;
            while (resources.hasMoreElements()) {
                URL url = resources.nextElement();
                log.debug("Scanning maps directory: {}", url);
                
                // Для classpath ресурсов нужно другой подход
                // Загружаем известные карты напрямую
                loadKnownMaps(resourcePath);
                loaded++;
            }
            
            if (loaded == 0) {
                log.warn("No maps directory found at: {}", resourcePath);
            }
            
            log.info("Loaded {} maps", availableMaps.size());
            
        } catch (IOException e) {
            log.error("Failed to load maps from: {}", resourcePath, e);
        }
    }
    
    /**
     * Загружает известные карты напрямую (для JAR resources).
     */
    private void loadKnownMaps(String resourcePath) {
        // Список известных карт microRTS
        String[] knownMaps = {
            "bases8x8",
            "EightBasesWorkers16x12",
            "basesWorkers32x32A",
            "BWDistantResources32x32",
            "DoubleGame24x24",
            "NoWhereToRun9x8",
            "barricades24x24",
            "chambers32x32",
            "itsNotSafe",
            "GardenOfWar64x64"
        };
        
        for (String mapId : knownMaps) {
            String mapPath = resourcePath + mapId + ".xml";
            
            try (InputStream is = getClass().getClassLoader().getResourceAsStream(mapPath)) {
                if (is != null) {
                    availableMaps.put(mapId, mapPath);
                    log.debug("Found map: {}", mapId);
                }
            } catch (IOException e) {
                log.debug("Map not found: {}", mapId);
            }
        }
    }
    
    /**
     * Возвращает список ID всех доступных карт.
     */
    public List<String> getAvailableMapIds() {
        return new ArrayList<>(availableMaps.keySet());
    }
    
    /**
     * Проверяет, существует ли карта с данным ID.
     */
    public boolean hasMap(String mapId) {
        return availableMaps.containsKey(mapId);
    }
    
    /**
     * Возвращает путь к карте по её ID.
     * 
     * @throws IllegalArgumentException если карта не найдена
     */
    public String getMapPath(String mapId) {
        if (!hasMap(mapId)) {
            throw new IllegalArgumentException(
                "Map not found: " + mapId + ". Available: " + getAvailableMapIds());
        }
        return availableMaps.get(mapId);
    }
    
    /**
     * Валидирует список карт из спецификации.
     * 
     * @throws IllegalArgumentException если хотя бы одна карта не найдена
     */
    public void validateMaps(List<String> mapIds) {
        List<String> missing = new ArrayList<>();
        
        for (String mapId : mapIds) {
            if (!hasMap(mapId)) {
                missing.add(mapId);
            }
        }
        
        if (!missing.isEmpty()) {
            throw new IllegalArgumentException(
                "Maps not found: " + missing + ". Available: " + getAvailableMapIds());
        }
    }
    
    /**
     * Возвращает количество доступных карт.
     */
    public int getMapCount() {
        return availableMaps.size();
    }
}


