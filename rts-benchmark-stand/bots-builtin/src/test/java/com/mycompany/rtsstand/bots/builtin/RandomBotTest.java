package com.mycompany.rtsstand.bots.builtin;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Тесты для RandomBot.
 */
class RandomBotTest {

    @Test
    void testBotCreation() {
        RandomBot bot = new RandomBot();
        assertNotNull(bot);
        assertEquals("RandomBot", bot.getName());
        assertNotNull(bot.getDescription());
    }
}

