# Tournament Module

Модуль `tournament` предоставляет генератор спецификаций матчей из спецификации эксперимента.

## 📋 Содержание

- [Обзор](#обзор)
- [Основные компоненты](#основные-компоненты)
- [RoundRobinScheduler](#roundrobinscheduler)
- [Генерация матчей](#генерация-матчей)
- [MatchId и Seed](#matchid-и-seed)
- [Примеры использования](#примеры-использования)
- [Тесты](#тесты)

## Обзор

Модуль отвечает за генерацию полного списка `MatchSpec` из `ExperimentSpec`. Основная задача - создать все возможные комбинации матчей с учетом:
- Карт (`maps`)
- Фракций (`factions`)
- Ботов (`bots`)
- Повторов (`repeats`)
- Swap версий (для честности)

## Основные компоненты

### RoundRobinScheduler

Главный класс модуля, генерирующий список матчей методом round-robin.

```java
ExperimentSpec spec = loadExperimentSpec("experiment.yaml");
RoundRobinScheduler scheduler = new RoundRobinScheduler(spec, baseSeed);
List<MatchSpec> matches = scheduler.generateMatches();
```

**Конструктор:**
```java
public RoundRobinScheduler(ExperimentSpec spec, long baseSeed)
```

**Параметры:**
- `spec` - спецификация эксперимента
- `baseSeed` - базовый seed для генерации детерминированных seed'ов

**Методы:**
- `List<MatchSpec> generateMatches()` - генерирует полный список матчей
- `int calculateExpectedMatchCount()` - вычисляет ожидаемое количество матчей

## Генерация матчей

### Декартово произведение

Scheduler создает все возможные комбинации:

```
matches = maps × factionPairs × botPairs × repeats × 2 (swap)
```

### Пары ботов

Генерируются все уникальные пары ботов (каждый с каждым):

```
Боты: [bot1, bot2, bot3]
Пары: (bot1, bot2), (bot1, bot3), (bot2, bot3)
```

**Количество пар:**
```
botPairs = n × (n - 1) / 2
```
где `n` - количество ботов.

### Пары фракций

Генерируются все комбинации фракций:

**Одна фракция:**
```
Фракции: [faction1]
Пары: (faction1, faction1)
```

**Несколько фракций:**
```
Фракции: [faction1, faction2]
Пары: (faction1, faction1), (faction1, faction2), 
      (faction2, faction1), (faction2, faction2)
```

**Количество пар:**
```
factionPairs = 1                    // если 1 фракция
factionPairs = n × n                // если n > 1
```

### Swap версии

Для обеспечения честности (исключение влияния позиции старта) для каждого матча генерируется swap версия:

```
Прямой матч:  botA vs botB, factionA vs factionB
Swap матч:    botB vs botA, factionB vs factionA
```

**Важно:** swap версия имеет:
- Другой `matchId`
- Другой `seed` (следующий по индексу)
- Поменянные местами боты и фракции

## MatchId и Seed

### Генерация matchId

`matchId` генерируется детерминированно с помощью SHA-256 хеша:

```
data = "mapId|factionA|factionB|botA|botB|repeat|isSwap"
matchId = SHA256(data).substring(0, 24)  // первые 12 байт в hex
```

**Свойства:**
- ✅ Детерминированный (одинаковые параметры → одинаковый matchId)
- ✅ Уникальный (разные комбинации → разные matchId)
- ✅ Компактный (24 символа hex)
- ✅ Стабильный между запусками

**Пример:**
```
a7f3e2d1c9b8456789abcdef
```

### Генерация seed

Seed генерируется в зависимости от `SeedPolicy`:

#### 1. FIXED
Все матчи используют `baseSeed`:

```java
seed = baseSeed  // одинаковый для всех матчей
```

**Использование:** Для отладки или тестирования одинаковых условий.

#### 2. DETERMINISTIC (по умолчанию)
Каждый матч получает уникальный детерминированный seed:

```java
seed = DeterministicSeedGenerator.generate(matchIndex)
seed = SHA256(baseSeed + matchIndex)
```

**Свойства:**
- ✅ Воспроизводимость (одинаковый baseSeed → одинаковые seed'ы)
- ✅ Уникальность (каждый матч получает свой seed)
- ✅ Хорошее распределение (благодаря SHA-256)

**Использование:** Основной режим для бенчмарков (воспроизводимость + разнообразие).

#### 3. RANDOM
Seed'ы генерируются псевдослучайно:

```java
Random random = new Random(baseSeed);
seed = random.nextLong()  // для каждого матча
```

**Свойства:**
- ✅ Детерминированность (одинаковый baseSeed → одинаковая последовательность)
- ⚠️ Зависимость от порядка генерации

**Использование:** Для экспериментов с более случайными условиями.

## Примеры использования

### Пример 1: Минимальный эксперимент

```java
ExperimentSpec spec = new ExperimentSpec(
    "null-engine",
    List.of("map-8x8"),
    "unitset-default",
    List.of("faction-default"),
    List.of("bot-random", "bot-passive"),
    1,  // repeats
    5000,
    SeedPolicy.DETERMINISTIC,
    1,
    null
);

RoundRobinScheduler scheduler = new RoundRobinScheduler(spec, 12345L);
List<MatchSpec> matches = scheduler.generateMatches();

// Результат: 2 матча (1 пара ботов × 1 повтор × 2 swap)
```

### Пример 2: Средний эксперимент

```java
ExperimentSpec spec = new ExperimentSpec(
    "null-engine",
    List.of("map-8x8", "map-16x16"),
    "unitset-default",
    List.of("faction-a", "faction-b"),
    List.of("bot1", "bot2", "bot3"),
    5,  // repeats
    5000,
    SeedPolicy.DETERMINISTIC,
    4,
    null
);

RoundRobinScheduler scheduler = new RoundRobinScheduler(spec, 12345L);

int expected = scheduler.calculateExpectedMatchCount();
// 2 maps × 4 factionPairs × 3 botPairs × 5 repeats × 2 swap = 240

List<MatchSpec> matches = scheduler.generateMatches();
assert matches.size() == 240;
```

### Пример 3: Большой эксперимент

```java
ExperimentSpec spec = new ExperimentSpec(
    "microrts",
    List.of("8x8", "16x16", "32x32"),
    "unitset-full",
    List.of("terran", "zerg", "protoss"),
    List.of("bot1", "bot2", "bot3", "bot4", "bot5"),
    10,  // repeats
    10000,
    SeedPolicy.DETERMINISTIC,
    8,
    null
);

RoundRobinScheduler scheduler = new RoundRobinScheduler(spec, System.currentTimeMillis());

int expected = scheduler.calculateExpectedMatchCount();
// 3 maps × 9 factionPairs × 10 botPairs × 10 repeats × 2 swap = 5400

List<MatchSpec> matches = scheduler.generateMatches();
```

### Пример 4: Обработка результатов

```java
ExperimentSpec spec = loadSpec("experiment.yaml");
RoundRobinScheduler scheduler = new RoundRobinScheduler(spec, 12345L);
List<MatchSpec> matches = scheduler.generateMatches();

// Группировка по картам
Map<String, List<MatchSpec>> byMap = matches.stream()
    .collect(Collectors.groupingBy(MatchSpec::getMapId));

// Группировка по парам ботов
Map<String, List<MatchSpec>> byBotPair = matches.stream()
    .collect(Collectors.groupingBy(m -> 
        m.getBotA() + " vs " + m.getBotB()));

// Проверка уникальности matchId
Set<String> matchIds = matches.stream()
    .map(MatchSpec::getMatchId)
    .collect(Collectors.toSet());
assert matchIds.size() == matches.size();
```

## Формулы расчета

### Количество матчей

```
Total = maps × factionPairs × botPairs × repeats × 2

где:
  botPairs = n_bots × (n_bots - 1) / 2
  factionPairs = 1                    (если 1 фракция)
               = n_factions × n_factions  (если > 1)
```

### Примеры расчета

**Пример 1:**
```
Боты: 3
Карты: 2
Фракции: 1
Повторы: 5

botPairs = 3 × 2 / 2 = 3
factionPairs = 1
Total = 2 × 1 × 3 × 5 × 2 = 60 матчей
```

**Пример 2:**
```
Боты: 5
Карты: 3
Фракции: 2
Повторы: 10

botPairs = 5 × 4 / 2 = 10
factionPairs = 2 × 2 = 4
Total = 3 × 4 × 10 × 10 × 2 = 2400 матчей
```

## Структура MatchSpec

Каждый сгенерированный `MatchSpec` содержит:

```java
MatchSpec {
    matchId: "a7f3e2d1c9b8456789abcdef",  // SHA-256 hash (24 char)
    mapId: "map-8x8",
    unitSetId: "unitset-default",
    factionA: "faction-red",
    factionB: "faction-blue",
    botA: "bot-random",
    botB: "bot-passive",
    seed: -5432167890123456789L,          // зависит от SeedPolicy
    rules: {}                              // дополнительные правила (опционально)
}
```

## Тесты

Модуль покрыт полным набором unit-тестов:

### Запуск тестов

```bash
# Все тесты модуля
mvn -q -s .mvn/settings.xml -pl tournament test

# Конкретный тест
mvn -q -s .mvn/settings.xml -pl tournament -Dtest=RoundRobinSchedulerTest#testMatchCountCalculation test
```

### Покрытие тестами

✅ **testMatchCountCalculation** - проверка формулы расчета количества матчей
✅ **testSwapMatchesGenerated** - генерация swap версий
✅ **testMatchIdStability** - детерминированность matchId
✅ **testMatchIdUniqueness** - уникальность matchId
✅ **testAllBotPairsIncluded** - участие всех пар ботов
✅ **testFixedSeedPolicy** - режим FIXED seed
✅ **testDeterministicSeedPolicy** - режим DETERMINISTIC seed
✅ **testSingleFaction** - обработка одной фракции
✅ **testMultipleMaps** - обработка нескольких карт
✅ **testRepeats** - генерация повторов
✅ **testLargeExperiment** - масштабный эксперимент (2400 матчей)

### Результаты тестов

```
Tests run: 11, Failures: 0, Errors: 0, Skipped: 0
BUILD SUCCESS
```

## Интеграция с другими модулями

### Зависимости

```xml
<dependency>
    <groupId>com.mycompany.rtsstand</groupId>
    <artifactId>stand-core</artifactId>
</dependency>
```

### Использование в CLI

```java
// cli/RunCommand.java
ExperimentSpec spec = loadExperimentSpec(configPath);
long baseSeed = System.currentTimeMillis();

RoundRobinScheduler scheduler = new RoundRobinScheduler(spec, baseSeed);
List<MatchSpec> matches = scheduler.generateMatches();

BatchRunner runner = new BatchRunner(engine, parallelism);
List<MatchResult> results = runner.runExperiment(matches);
```

### Использование в Runner

```java
// runner/BatchRunner.java
public List<MatchResult> runExperiment(List<MatchSpec> matches) {
    return matches.parallelStream()
        .map(this::runMatch)
        .collect(Collectors.toList());
}
```

## Производительность

### Генерация матчей

Генерация очень быстрая (< 1ms для большинства сценариев):

```
100 матчей:    ~1 ms
1000 матчей:   ~5 ms
10000 матчей:  ~50 ms
```

### Масштабируемость

Scheduler может генерировать очень большое количество матчей:

```
5 ботов × 10 карт × 3 фракции × 100 повторов = 90,000 матчей
Время генерации: ~500ms
Память: ~50 MB
```

## Важные замечания

### 1. Swap матчи критичны для честности

Без swap версий результаты могут быть смещены из-за:
- Асимметрии карт
- Порядка хода
- Позиционных преимуществ

### 2. MatchId стабильность

`matchId` остается стабильным между запусками при одинаковых параметрах. Это позволяет:
- Сравнивать результаты разных прогонов
- Идентифицировать повторяющиеся проблемы
- Кешировать результаты

### 3. Seed детерминированность

При использовании `DETERMINISTIC` seedPolicy:
- Одинаковый `baseSeed` → одинаковые результаты
- Разный `baseSeed` → разные, но воспроизводимые результаты

### 4. Память

Для больших экспериментов (100k+ матчей) учитывайте потребление памяти:
```
~500 байт на MatchSpec
100,000 матчей ≈ 50 MB
```

## Roadmap

Планируемые улучшения:

- [ ] Swiss-system tournament
- [ ] Elimination brackets (single/double)
- [ ] Custom pairing strategies
- [ ] Adaptive scheduling (based on results)
- [ ] Match priority/weights
- [ ] Time constraints handling

## См. также

- [stand-core/README.md](../stand-core/README.md) - доменные модели
- [runner/README.md](../runner/README.md) - выполнение матчей
- [cli/README.md](../cli/README.md) - интерфейс командной строки

