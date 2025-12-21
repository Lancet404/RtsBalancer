# Engine microRTS Module

Адаптер для интеграции [microRTS](https://github.com/santiontanon/microrts) движка в RTS Benchmark Stand.

## 📋 Содержание

- [Обзор](#обзор)
- [Режимы работы](#режимы-работы)
- [Установка microRTS](#установка-microrts)
- [Использование](#использование)
- [Архитектура](#архитектура)
- [Детерминированность](#детерминированность)
- [Roadmap](#roadmap)

## Обзор

Модуль `engine-microrts` предоставляет адаптер для запуска матчей на движке microRTS.

**Особенности:**
- ✅ Headless запуск (без GUI)
- ✅ Детерминированность при фиксированном seed
- ✅ Fallback режим для работы без установленного microRTS
- ✅ Поддержка нескольких карт
- ✅ Базовая статистика матчей

## Режимы работы

### 1. Fallback режим (по умолчанию)

Если microRTS не установлен, используется fallback режим для тестирования инфраструктуры:

```
WARN: microRTS не найден. Используется fallback режим.
```

**Fallback режим:**
- Симулирует матчи детерминированно
- Генерирует реалистичную статистику
- Длительность: 100-300 тиков
- Победитель определяется от seed
- Подходит для тестирования pipeline

### 2. Real режим (TODO)

При установленном microRTS запускаются реальные матчи:

```java
// TODO: Реализовать интеграцию с microRTS API
PhysicalGameState pgs = loadMap(mapId);
UnitTypeTable utt = loadUnitTypeTable(unitSetId);
GameState gameState = new GameState(pgs, utt);
gameState.setRandomSeed(seed); // Детерминированность!
```

## Установка microRTS

См. [MICRORTS_SETUP.md](../MICRORTS_SETUP.md) для подробных инструкций.

**Краткая версия:**

```bash
# Вариант 1: Git Submodule
cd rts-benchmark-stand
git submodule add https://github.com/santiontanon/microrts.git third_party/microrts
cd third_party/microrts
./gradlew build

# Вариант 2: Локальная установка
cd ..
git clone https://github.com/santiontanon/microrts.git
cd microrts
./gradlew build
```

**Подключение к проекту:**

Раскомментируйте зависимость в `engine-microrts/pom.xml`:

```xml
<dependency>
    <groupId>com.github.santiontanon</groupId>
    <artifactId>microrts</artifactId>
    <version>1.0.0</version>
    <scope>system</scope>
    <systemPath>${project.basedir}/../third_party/microrts/build/libs/microrts.jar</systemPath>
</dependency>
```

## Использование

### Конфигурация

Создайте `experiment-microrts.yaml`:

```yaml
engineId: microrts

maps:
  - basesWorkers8x8
  - basesWorkers16x16

unitSetId: default

factions:
  - default

bots:
  - bot-random
  - bot-rush
  - bot-passive

repeats: 10
maxTicks: 3000
seedPolicy: DETERMINISTIC
parallelism: 4
```

### Запуск

```bash
# С fallback режимом (без microRTS)
java -jar cli/target/rts-stand.jar run \
  --config configs/experiment-microrts.yaml \
  --out runs

# С реальным microRTS (после установки)
# То же самое, но будет использовать real режим
```

### Результаты

```bash
runs/2025-12-21T16-47-03_d7041175/
├── run.json          # Fingerprint + config
├── matches.csv       # 121 строка (120 матчей + header)
└── summary.json      # Агрегированные метрики
```

**Пример matches.csv:**

```csv
matchId,winner,ticks,endReason,resourcesA,resourcesB,unitsA,unitsB,killsA,killsB,actionsA,actionsB,errors
0d6d792a...,A,106,VICTORY,1332,1271,14,5,1,4,2438,2120,
b4ef03eb...,DRAW,143,VICTORY,1343,1254,19,8,1,9,3289,2288,
```

**Пример summary.json:**

```json
{
  "totalMatches": 120,
  "bots": ["bot-random", "bot-rush", "bot-passive"],
  "winrates": {
    "bot-random": {
      "bot-rush": {"wins": 19, "losses": 16, "draws": 5, "winrate": "0.48"}
    }
  },
  "fairness": "0.055",
  "durationStats": {
    "avgTicks": "185.42",
    "medianTicks": 186,
    "p95Ticks": 289
  },
  "apmStats": {
    "avgApmA": "24531.23",
    "avgApmB": "18765.45"
  }
}
```

## Архитектура

### MicroRtsEngine

Главный класс адаптера:

```java
public class MicroRtsEngine implements GameEngine {
    @Override
    public String getId() { return "microrts"; }
    
    @Override
    public String getVersion() { return "1.0.0"; }
    
    @Override
    public MatchResult runMatch(
        MatchSpec spec,
        BotController botA,
        BotController botB
    ) throws Exception {
        // Fallback или Real режим
    }
}
```

**Методы:**
- `checkMicroRtsAvailability()` - проверка доступности microRTS
- `runRealMatch()` - запуск с microRTS (TODO)
- `runFallbackMatch()` - симуляция без microRTS
- `loadMap()` - загрузка карт (TODO)
- `loadUnitTypeTable()` - загрузка unit types (TODO)

### MicroRtsBotAdapter

Адаптер BotController → microRTS AI:

```java
public class MicroRtsBotAdapter implements BotController {
    private Object microRtsAI; // AI from microRTS
    
    @Override
    public void init(MatchContext context) {
        // Создать microRTS AI
    }
    
    @Override
    public List<Action> onTick(GameStateView state) {
        // Вызвать AI и конвертировать результат
    }
}
```

**Поддерживаемые типы ботов (TODO):**
- `random`: RandomBiasedAI
- `rush`: WorkerRush
- `passive`: PassiveAI

## Детерминированность

### Fallback режим

Детерминированность обеспечивается через `Random(seed)`:

```java
Random random = new Random(spec.getSeed());
int ticks = minTicks + random.nextInt(maxTicks - minTicks + 1);
Winner winner = determineWinner(random);
```

**Проверка:**

```bash
# Запустить дважды с одинаковым seed
# Результаты должны быть идентичны
```

### Real режим (TODO)

```java
GameState gameState = new GameState(pgs, utt);
gameState.setRandomSeed(spec.getSeed()); // Детерминированность!
```

## Тесты

```bash
# Запуск тестов
mvn -s .mvn/settings.xml -pl engine-microrts test
```

**Покрытие:**
- ✅ `testEngineMetadata` - ID и версия
- ✅ `testFallbackMatch` - fallback режим
- ✅ `testDeterminism` - одинаковый seed → одинаковый результат
- ✅ `testMultipleMatches` - 20 матчей без ошибок
- ✅ `testDifferentSeeds` - разные seed'ы работают
- ✅ `testStatsPresent` - статистика корректна

## Roadmap

### Phase 1: Fallback (✅ Готово)
- ✅ Fallback режим для тестирования
- ✅ Детерминированность
- ✅ Базовая статистика
- ✅ Unit-тесты

### Phase 2: Real Integration (TODO)
- [ ] Загрузка карт из microRTS
- [ ] Загрузка UnitTypeTable
- [ ] Создание GameState
- [ ] Запуск headless матчей
- [ ] Определение победителя
- [ ] Сбор реальной статистики

### Phase 3: Bot Adapters (TODO)
- [ ] MicroRtsBotAdapter полная реализация
- [ ] RandomBiasedAI
- [ ] WorkerRush
- [ ] PassiveAI
- [ ] Custom bot support

### Phase 4: Advanced Features (TODO)
- [ ] Подсчёт kills (требует трекинга)
- [ ] Replay сохранение
- [ ] Trace логирование
- [ ] Performance оптимизации
- [ ] Поддержка custom unit types

## Примечания

### Статистика

**Доступно в fallback:**
- ✅ Winner (A/B/DRAW)
- ✅ Ticks (длительность)
- ✅ Resources (симулированные)
- ✅ Units (симулированные)
- ✅ Actions (симулированные)

**TODO в real режиме:**
- ⚠️ Kills - требует трекинга в процессе матча
- ⚠️ Actions - нужен API для подсчёта

### Производительность

**Fallback режим:**
```
120 матчей за ~15ms
Throughput: ~8000 матчей/сек
```

**Real режим (ожидаемо):**
```
120 матчей за ~30-60 секунд
Throughput: ~2-4 матча/сек
```

### Карты

**Доступные карты в microRTS:**
```
maps/8x8/basesWorkers8x8.xml
maps/16x16/basesWorkers16x16.xml
maps/24x24/basesWorkers24x24.xml
maps/32x32/basesWorkers32x32.xml
```

**Использование:**
```yaml
maps:
  - basesWorkers8x8   # Маленькая карта
  - basesWorkers16x16 # Средняя карта
  - basesWorkers24x24 # Большая карта
```

## См. также

- [MICRORTS_SETUP.md](../MICRORTS_SETUP.md) - установка microRTS
- [engine-api/README.md](../engine-api/README.md) - интерфейсы движка
- [cli/README.md](../cli/README.md) - использование CLI

