package com.mycompany.rtsstand.bots.builtin;

import com.mycompany.rtsstand.bots.Bot;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Бот, совершающий случайные действия.
 */
public class RandomBot implements Bot {
    private static final Logger log = LoggerFactory.getLogger(RandomBot.class);

    @Override
    public String getName() {
        return "RandomBot";
    }

    @Override
    public String getDescription() {
        return "Бот, выполняющий случайные действия";
    }
}

