package com.mycompany.rtsstand.engine;

import java.util.Collections;
import java.util.List;

/**
 * Фиктивный контроллер бота для тестирования.
 * Не выполняет никаких действий.
 */
public class DummyBotController implements BotController {
    private boolean initialized = false;
    private boolean closed = false;

    @Override
    public void init(MatchContext context) {
        this.initialized = true;
    }

    @Override
    public List<Action> onTick(GameStateView state) {
        return Collections.emptyList();
    }

    @Override
    public void close() {
        this.closed = true;
    }

    public boolean isInitialized() {
        return initialized;
    }

    public boolean isClosed() {
        return closed;
    }
}

