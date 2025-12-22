package com.mycompany.rtsstand.cli;

import picocli.CommandLine;
import picocli.CommandLine.Command;

/**
 * Главная точка входа в приложение.
 */
@Command(
    name = "rts-stand",
    mixinStandardHelpOptions = true,
    version = "1.0.0",
    description = "Стенд для бенчмаркинга RTS ботов",
    subcommands = {
        RunCommand.class,
        OptimizeCommand.class
    }
)
public class Main {
    
    public static void main(String[] args) {
        int exitCode = new CommandLine(new Main()).execute(args);
        System.exit(exitCode);
    }
}

