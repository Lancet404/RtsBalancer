package com.mycompany.rtsstand.assets;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Тесты для AssetLoader.
 */
class AssetLoaderTest {

    @Test
    void testAssetLoaderCreation() {
        AssetLoader loader = new AssetLoader();
        assertNotNull(loader);
    }

    @Test
    void testLoadMap() {
        AssetLoader loader = new AssetLoader();
        Object map = loader.loadMap("test-map");
        assertNotNull(map);
    }

    @Test
    void testLoadUnits() {
        AssetLoader loader = new AssetLoader();
        Object units = loader.loadUnits();
        assertNotNull(units);
    }
}

