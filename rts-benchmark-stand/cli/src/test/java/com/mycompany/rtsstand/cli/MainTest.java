package com.mycompany.rtsstand.cli;

import org.junit.jupiter.api.Test;
import picocli.CommandLine;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Тесты для Main CLI.
 */
class MainTest {

    @Test
    void testMainCreation() {
        Main main = new Main();
        assertNotNull(main);
    }

    @Test
    void testCommandLineHelp() {
        Main main = new Main();
        CommandLine cmd = new CommandLine(main);
        
        // Проверяем, что help работает
        int exitCode = cmd.execute("--help");
        assertEquals(0, exitCode);
    }

    @Test
    void testCommandLineVersion() {
        Main main = new Main();
        CommandLine cmd = new CommandLine(main);
        
        // Проверяем, что version работает
        int exitCode = cmd.execute("--version");
        assertEquals(0, exitCode);
    }
}

