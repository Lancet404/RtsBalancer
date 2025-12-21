# Engine API Module

Модуль содержит интерфейсы игрового движка и тестовую реализацию `NullEngine`.

## Структура

### Интерфейсы

#### GameEngine

Основной интерфейс движка RTS-игры.

```java
public interface GameEngine {
    String getId();
    String getVersion();
    MatchResult runMatch(
        MatchSpec spec,
        BotController botControllerA,
        BotController botControllerB
    ) throws Exception;
}
```

**Использование:**

```java
GameEngine engine = new NullEngine();
MatchSpec spec = ...; // из stand-core
BotController botA = ...;
BotController botB = ...;

MatchResult result = engine.runMatch(spec, botA, botB);
```

#### BotController

Интерфейс контроллера бота (AutoCloseable для корректного освобождения ресурсов).

```java
public interface BotController extends AutoCloseable {
    void init(MatchContext context) throws Exception;
    List<Action> onTick(GameStateView state) throws Exception;
    void close() throws Exception;
}
```

**Жизненный цикл:**

1. `init()` - вызывается перед началом матча
2. `onTick()` - вызывается каждый тик игры
3. `close()` - вызывается после окончания матча

**Try-with-resources:**

```java
try (BotController botA = new MyBot();
     BotController botB = new AnotherBot()) {
    
    botA.init(context);
    botB.init(context);
    // ... запуск матча ...
} // close() вызывается автоматически
```

### Модели данных

#### MatchContext

Неизменяемый контекст матча - параметры игры.

```java
MatchContext context = new MatchContext(
    "map_8x8",        // mapId
    "standard_units", // unitSetId
    "humans",         // factionA
    "orcs",           // factionB
    Map.of("fogOfWar", true, "timeLimit", 300), // rules
    12345L            // seed
);
```

**Поля:**
- `mapId` - идентификатор карты
- `unitSetId` - набор юнитов
- `factionA/B` - фракции игроков
- `rules` - дополнительные правила (Map)
- `seed` - seed для воспроизводимости

#### GameStateView

Read-only снапшот состояния игры. Передается ботам через `onTick()`.

```java
GameStateView state = new GameStateView(
    42,                          // tick
    Map.of("gold", 500),         // resourcesA
    Map.of("gold", 300),         // resourcesB
    new UnitsSummary(10, ...),   // unitsA
    new UnitsSummary(8, ...)     // unitsB
);
```

**UnitsSummary:**
```java
UnitsSummary units = new UnitsSummary(
    15,                                    // totalCount
    Map.of("worker", 5, "soldier", 10)    // countsByType
);
```

#### Action

Абстрактное действие/приказ от бота.

```java
// Простое действие
Action action = Action.simple("wait");

// Действие с параметрами
Action action = Action.withParams(
    "move",
    Map.of("unitId", 123, "x", 10, "y", 20)
);
```

**Поля:**
- `type` - тип действия (строка)
- `parameters` - параметры (Map)

### Реализации

#### NullEngine

Тестовая реализация движка без реальной симуляции.

**Особенности:**
- Детерминированность: одинаковый seed → одинаковый результат
- Быстрота: 100 матчей за < 10ms
- Два режима:
  - `callBots=false` - не вызывает ботов (максимальная скорость)
  - `callBots=true` - вызывает `init/onTick/close` для тестирования интеграции

**Конструкторы:**

```java
// Дефолт: 100 тиков, без вызова ботов
NullEngine engine = new NullEngine();

// Кастомные параметры
NullEngine engine = new NullEngine(50, true);
//                                  ^    ^
//                            defaultTicks callBots
```

**Как работает:**

1. Использует `seed` из `MatchSpec` для детерминированности
2. Симулирует `N` тиков (из `rules.maxTicks` или `defaultTicks`)
3. Победитель определяется псевдослучайно от seed:
   - 45% - A
   - 45% - B
   - 10% - DRAW
4. Генерирует детерминированную статистику (ресурсы, юниты, убийства)

**Использование:**

```java
NullEngine engine = new NullEngine();

MatchSpec spec = new MatchSpec(..., seed: 42L, ...);
BotController botA = new DummyBotController();
BotController botB = new DummyBotController();

MatchResult result = engine.runMatch(spec, botA, botB);
// result детерминирован от seed=42
```

#### DummyBotController

Заглушка бота для тестирования.

```java
DummyBotController bot = new DummyBotController();

bot.init(context);  // ничего не делает
List<Action> actions = bot.onTick(state);  // возвращает пустой список
bot.close();  // ничего не делает

// Проверка состояния
assertTrue(bot.isInitialized());
assertTrue(bot.isClosed());
```

## Тесты

### NullEngineTest (9 тестов)

✅ **testBasicMatch** - базовый запуск матча
✅ **testDeterminism** - одинаковый seed → одинаковый результат
✅ **testDifferentSeedsProduceDifferentResults** - разные seeds → разные результаты
✅ **testMultipleMatches** - 100 матчей быстро (< 1 сек)
✅ **testEngineMetadata** - getId() и getVersion()
✅ **testCustomTickCount** - кастомное количество тиков
✅ **testWithBotCalls** - вызов методов ботов
✅ **testReproducibilityAcrossRuns** - стабильность алгоритма
✅ **testStatsValidity** - корректность статистики

**Результат:**
```
Tests run: 9, Failures: 0, Errors: 0, Skipped: 0
Распределение побед: {A=46, B=43, DRAW=11}
100 матчей за 3ms
```

## Критерии готовности

✅ **Выполнено:**

1. **Интерфейсы:**
   - ✅ GameEngine (getId, getVersion, runMatch)
   - ✅ BotController (init, onTick, close)
   - ✅ MatchContext (map/unitset/factions/rules/seed)
   - ✅ GameStateView (tick, resources, units summary)
   - ✅ Action (type + parameters)

2. **NullEngine:**
   - ✅ Детерминированная симуляция
   - ✅ 100 матчей быстро (< 10ms)
   - ✅ Генерация MatchResult

3. **Тесты:**
   - ✅ Детерминированность (одинаковый seed → одинаковый результат)
   - ✅ Быстродействие (100 матчей < 1 сек)
   - ✅ 9 unit-тестов проходят

## Примеры использования

### Простой матч

```java
// Создаем движок
NullEngine engine = new NullEngine();

// Создаем спецификацию матча
MatchSpec spec = new MatchSpec(
    "match-001",
    "map_8x8",
    "standard",
    "humans",
    "orcs",
    "bot1",
    "bot2",
    12345L,
    Map.of("maxTicks", 1000)
);

// Создаем контроллеры ботов
BotController botA = new DummyBotController();
BotController botB = new DummyBotController();

// Запускаем матч
MatchResult result = engine.runMatch(spec, botA, botB);

System.out.println("Winner: " + result.getWinner());
System.out.println("Ticks: " + result.getTicks());
```

### Тестирование турнира

```java
NullEngine engine = new NullEngine();

// Генератор детерминированных seed'ов
DeterministicSeedGenerator seedGen = 
    new DeterministicSeedGenerator(42L);

List<MatchResult> results = new ArrayList<>();

// Быстро прогоняем много матчей
for (int i = 0; i < 100; i++) {
    long seed = seedGen.generate(i);
    
    MatchSpec spec = new MatchSpec(
        "match-" + i,
        "map1", "units", "f1", "f2",
        "bot1", "bot2",
        seed,
        Map.of()
    );
    
    results.add(engine.runMatch(
        spec,
        new DummyBotController(),
        new DummyBotController()
    ));
}

// Анализ результатов
long winsA = results.stream()
    .filter(r -> r.getWinner() == Winner.A)
    .count();
    
System.out.println("Bot A wins: " + winsA + "/100");
```

### Реализация своего контроллера

```java
public class MyBotController implements BotController {
    private MatchContext context;
    private Random rng;
    
    @Override
    public void init(MatchContext context) throws Exception {
        this.context = context;
        this.rng = new Random(context.getSeed());
        System.out.println("Bot initialized with seed: " + context.getSeed());
    }
    
    @Override
    public List<Action> onTick(GameStateView state) throws Exception {
        // Простая стратегия: случайное действие
        if (rng.nextDouble() < 0.1) {
            return List.of(Action.simple("build_worker"));
        }
        return Collections.emptyList();
    }
    
    @Override
    public void close() throws Exception {
        System.out.println("Bot closed");
    }
}
```

### Воспроизводимое тестирование

```java
long seed = 99999L;
MatchSpec spec = createSpec(seed);

// Первый запуск
MatchResult result1 = engine.runMatch(spec, botA1, botB1);

// Второй запуск с тем же seed
MatchResult result2 = engine.runMatch(spec, botA2, botB2);

// Результаты идентичны
assert result1.getWinner() == result2.getWinner();
assert result1.getTicks() == result2.getTicks();
assert result1.getStats().equals(result2.getStats());
```

## Зависимости

```xml
<dependencies>
    <!-- Внутренние -->
    <dependency>
        <groupId>com.mycompany.rtsstand</groupId>
        <artifactId>stand-core</artifactId>
    </dependency>
    
    <!-- Внешние -->
    <dependency>
        <groupId>org.slf4j</groupId>
        <artifactId>slf4j-api</artifactId>
    </dependency>
    <dependency>
        <groupId>org.junit.jupiter</groupId>
        <artifactId>junit-jupiter</artifactId>
        <scope>test</scope>
    </dependency>
</dependencies>
```

## Файлы модуля

```
engine-api/
├── src/main/java/
│   └── com/mycompany/rtsstand/engine/
│       ├── Action.java                 # Действие бота
│       ├── BotController.java          # Интерфейс контроллера
│       ├── DummyBotController.java     # Заглушка для тестов
│       ├── GameEngine.java             # Интерфейс движка
│       ├── GameStateView.java          # Read-only состояние
│       ├── MatchContext.java           # Контекст матча
│       ├── NullEngine.java             # Тестовая реализация
│       └── package-info.java
└── src/test/java/
    └── com/mycompany/rtsstand/engine/
        └── NullEngineTest.java         # 9 тестов
```

## Следующие шаги

Для интеграции реального движка (например, microRTS):

1. Реализовать `GameEngine` интерфейс
2. Адаптировать `BotController` к API движка
3. Конвертировать `MatchSpec` → конфигурация движка
4. Конвертировать результаты движка → `MatchResult`
5. Реализовать `GameStateView` из состояния движка

Пример: см. `engine-microrts` модуль (заглушка).

