package com.mycompany.rtsstand.engine.microrts;

import com.mycompany.rtsstand.bots.builtin.BuiltinMicroRtsBotFactory;
import com.mycompany.rtsstand.bots.builtin.BotFactory;
import com.mycompany.rtsstand.core.*;
import com.mycompany.rtsstand.engine.BotController;
import com.mycompany.rtsstand.engine.GameEngine;
import com.mycompany.rtsstand.assets.FactionProfileLoader;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import rts.GameState;
import rts.PhysicalGameState;
import rts.PlayerAction;
import rts.units.Unit;
import rts.units.UnitTypeTable;
import rts.units.UnitType;
import ai.core.AI;

import java.util.*;

/**
 * Адаптер для microRTS движка.
 * 
 * Использует прямые вызовы классов microRTS (без рефлексии).
 * 
 * Реализует:
 * - Загрузку карт из microRTS
 * - Headless запуск матчей
 * - Подсчёт базовых статистик
 */
public class MicroRtsEngine implements GameEngine {
    private static final Logger log = LoggerFactory.getLogger(MicroRtsEngine.class);
    
    private final FactionProfileLoader factionLoader;
    private final BotFactory botFactory;
    private volatile Map<String, BotSpec> botSpecsById = Map.of();
    
    public MicroRtsEngine() {
        // Загружаем фракции из classpath
        this.factionLoader = new FactionProfileLoader("factions/");
        this.botFactory = new BuiltinMicroRtsBotFactory();
    }

    /**
     * Регистрирует доступные боты для последующих матчей.
     *
     * Ключ: BotSpec.id. Выбор стратегии: BotSpec.impl.
     */
    public void setBotSpecs(List<BotSpec> botSpecs) {
        Objects.requireNonNull(botSpecs, "botSpecs не может быть null");
        Map<String, BotSpec> map = new HashMap<>();
        for (BotSpec b : botSpecs) {
            map.put(b.getId(), b);
        }
        this.botSpecsById = Map.copyOf(map);
        log.info("Зарегистрировано {} ботов (BotSpec) в MicroRtsEngine", this.botSpecsById.size());
    }
    
    @Override
    public String getId() {
        return "microrts";
    }
    
    @Override
    public String getVersion() {
        return "1.0.0";
    }
    
    @Override
    public MatchResult runMatch(
            MatchSpec spec,
            BotController botControllerA,
            BotController botControllerB) throws Exception {
        
        log.info("Запуск матча {} (seed={})", spec.getMatchId(), spec.getSeed());
        
        return runRealMatch(spec, botControllerA, botControllerB);
    }
    
    /**
     * Запускает реальный матч с microRTS.
     */
    private MatchResult runRealMatch(
            MatchSpec spec,
            BotController botControllerA,
            BotController botControllerB) throws Exception {
        
        try {
            // Загружаем базовый UnitTypeTable
            UnitTypeTable baseUtt = new UnitTypeTable();
            
            // Применяем фракции если они указаны
            UnitTypeTable utt;
            FactionSpec factionA = null;
            FactionSpec factionB = null;
            
            if (spec.getFactionA() != null && spec.getFactionB() != null) {
                // Загружаем фракции
                factionA = factionLoader.getFaction(spec.getFactionA());
                factionB = factionLoader.getFaction(spec.getFactionB());
                
                log.info("Применение фракций: {} vs {}", factionA.getId(), factionB.getId());
                
                // Создаем гибридный UnitTypeTable с модифицированными типами
                utt = FactionUnitTypeTableBuilder.buildHybridTable(baseUtt, factionA, factionB);
            } else {
                // Используем дефолтный UnitTypeTable
                utt = baseUtt;
                log.info("Используются дефолтные юниты");
            }
            
            // Загружаем карту с гибридным UnitTypeTable
            String mapPath = "maps/" + spec.getMapId() + ".xml";
            PhysicalGameState pgs = PhysicalGameState.load(mapPath, utt);
            
            log.info("Загружена карта: {}", spec.getMapId());
            
            // Применяем стартовые юниты фракций если используются фракции
            if (factionA != null && factionB != null) {
                applyFactionStartingUnits(pgs, utt, factionA, factionB);
            }
            
            // Создаем GameState
            GameState gameState = new GameState(pgs, utt);
            
            // NOTE: microRTS не поддерживает установку seed напрямую
            // Детерминированность обеспечивается через детерминированные AI
            
            // Создаем AI контроллеры с поддержкой фракций
            AI aiA = createMicroRtsAI(spec.getBotA(), utt, 0, factionA);
            AI aiB = createMicroRtsAI(spec.getBotB(), utt, 1, factionB);
            
            log.info("Инициализированы AI: {} vs {}", 
                    spec.getBotA(), spec.getBotB());
            
            // Получаем maxTicks из правил
            int maxTicks = spec.getRules() != null && spec.getRules().containsKey("maxTicks")
                    ? ((Number) spec.getRules().get("maxTicks")).intValue()
                    : 3000;
            
            int ticks = 0;
            int actionsA = 0;
            int actionsB = 0;
            
            // Основной игровой цикл
            while (!gameState.gameover() && ticks < maxTicks) {
                // Получаем действия от AI
                PlayerAction paA = aiA.getAction(0, gameState);
                PlayerAction paB = aiB.getAction(1, gameState);
                
                // Подсчитываем действия
                actionsA += countActions(paA);
                actionsB += countActions(paB);
                
                // Применяем действия
                gameState.issueSafe(paA);
                gameState.issueSafe(paB);
                
                // Симулируем один тик
                gameState.cycle();
                ticks++;
            }
            
            // Определяем победителя
            Winner winner = determineWinner(gameState);
            EndReason endReason = gameState.gameover() 
                    ? EndReason.VICTORY 
                    : EndReason.MAX_TICKS_REACHED;
            
            // Собираем статистику
            MatchResult.MatchStats stats = collectStats(gameState, actionsA, actionsB);
            
            log.info("Матч завершен: winner={}, ticks={}, endReason={}", 
                    winner, ticks, endReason);
            
            return new MatchResult(
                    spec.getMatchId(),
                    winner,
                    ticks,
                    endReason,
                    stats,
                    Collections.emptyList()
            );
            
        } catch (Exception e) {
            log.error("Ошибка при запуске матча microRTS", e);
            throw e;
        }
    }
    
    /**
     * Создает AI контроллер для бота microRTS.
     */
    private AI createMicroRtsAI(String botId, UnitTypeTable utt, int player, FactionSpec faction) {
        // Создаем AI с обернутым UnitTypeTable для фракции
        UnitTypeTable factionUtt = utt;
        
        if (faction != null) {
            // Создаем обертку UnitTypeTable которая перенаправляет запросы
            // на типы конкретной фракции
            factionUtt = new FactionAwareUnitTypeTable(utt, faction.getId(), player);
        }

        BotSpec botSpec = botSpecsById.get(botId);
        if (botSpec == null) {
            // fallback: считаем, что botId == impl
            log.warn("BotSpec не найден для botId='{}'. Будет использован fallback (impl=botId, default limits).", botId);
            botSpec = new BotSpec(botId, BotType.BUILTIN, botId, null, null);
        }

        return botFactory.create(botSpec, factionUtt);
    }
    
    /**
     * Подсчитывает количество действий в PlayerAction.
     */
    private int countActions(PlayerAction playerAction) {
        if (playerAction == null || playerAction.getActions() == null) {
            return 0;
        }
        // считаем только non-NONE (прокси APM)
        int cnt = 0;
        for (var p : playerAction.getActions()) {
            if (p.m_b != null && p.m_b.getType() != rts.UnitAction.TYPE_NONE) {
                cnt++;
            }
        }
        return cnt;
    }
    
    /**
     * Определяет победителя по состоянию игры.
     */
    private Winner determineWinner(GameState gameState) {
        int result = gameState.winner();
        
        // GameState.winner() возвращает: 
        // -1 (игра идет), 0 (player 0), 1 (player 1), -2 (draw)
        return switch (result) {
            case 0 -> Winner.A;
            case 1 -> Winner.B;
            default -> Winner.DRAW;
        };
    }
    
    /**
     * Собирает статистику матча из GameState.
     */
    private MatchResult.MatchStats collectStats(
            GameState gameState,
            int actionsA,
            int actionsB) {
        
        PhysicalGameState pgs = gameState.getPhysicalGameState();
        List<Unit> units = pgs.getUnits();
        
        int resourcesA = 0;
        int resourcesB = 0;
        int unitsA = 0;
        int unitsB = 0;
        
        // Подсчитываем юниты и ресурсы
        for (Unit unit : units) {
            int player = unit.getPlayer();
            int resources = unit.getResources();
            
            if (player == 0) {
                unitsA++;
                resourcesA += resources;
            } else if (player == 1) {
                unitsB++;
                resourcesB += resources;
            }
        }
        
        // TODO: Подсчет kills требует отслеживания уничтоженных юнитов
        // Пока возвращаем 0
        int killsA = 0;
        int killsB = 0;
        
        return new MatchResult.MatchStats(
                resourcesA, resourcesB,
                unitsA, unitsB,
                killsA, killsB,
                actionsA, actionsB
        );
    }
    
    /**
     * Применяет стартовые юниты фракций к игровому состоянию.
     */
    private void applyFactionStartingUnits(
            PhysicalGameState pgs,
            UnitTypeTable utt,
            FactionSpec factionA,
            FactionSpec factionB) {
        
        log.info("Применение стартовых юнитов фракций");
        
        // Удаляем существующие юниты игроков (кроме Resource)
        List<Unit> existingUnits = new ArrayList<>(pgs.getUnits());
        for (Unit unit : existingUnits) {
            if (!unit.getType().isResource && (unit.getPlayer() == 0 || unit.getPlayer() == 1)) {
                pgs.removeUnit(unit);
            }
        }
        
        // Добавляем стартовые юниты фракции A (player 0)
        addFactionStartingUnits(pgs, utt, factionA, 0);
        
        // Добавляем стартовые юниты фракции B (player 1)
        addFactionStartingUnits(pgs, utt, factionB, 1);
        
        log.info("Стартовые юниты применены");
    }
    
    /**
     * Добавляет стартовые юниты для игрока.
     */
    private void addFactionStartingUnits(
            PhysicalGameState pgs,
            UnitTypeTable utt,
            FactionSpec faction,
            int player) {
        
        int width = pgs.getWidth();
        int height = pgs.getHeight();
        
        // Определяем стартовую позицию в зависимости от игрока
        int startX = (player == 0) ? 1 : width - 2;
        int startY = height / 2;
        
        int offsetY = 0;
        for (String entityName : faction.getStartingEntities()) {
            // Конвертируем базовое имя в имя фракции
            String factionEntityName = entityName.contains("_") ? entityName : 
                                       faction.getId() + "_" + entityName;
            
            UnitType unitType = utt.getUnitType(factionEntityName);
            if (unitType == null) {
                log.warn("Юнит {} не найден в UnitTypeTable", factionEntityName);
                continue;
            }
            
            // Размещаем юниты вертикально
            int y = startY + offsetY - (faction.getStartingEntities().size() / 2);
            if (y >= 0 && y < height && startX >= 0 && startX < width) {
                Unit unit = new Unit(player, unitType, startX, y, 0);
                pgs.addUnit(unit);
                log.debug("  Добавлен юнит: {} для игрока {} в ({}, {})", 
                        factionEntityName, player, startX, y);
            }
            
            offsetY++;
        }
    }
    
}
