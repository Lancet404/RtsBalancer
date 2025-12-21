package com.mycompany.rtsstand.bots.builtin;

import com.mycompany.rtsstand.bots.Bot;

/**
 * Пассивный бот, не совершающий никаких действий.
 */
public class PassiveBot implements Bot {

    @Override
    public String getName() {
        return "PassiveBot";
    }

    @Override
    public String getDescription() {
        return "Пассивный бот для тестирования";
    }
}

