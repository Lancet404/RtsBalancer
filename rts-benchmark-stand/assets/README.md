# assets

Модуль загрузки игровых ассетов: карты, наборы юнитов, фракции.

## Описание

Модуль `assets` предоставляет загрузчики для различных игровых ресурсов:

- **MapPackLoader** - загрузка карт из classpath
- **UnitSetLoader** - управление наборами юнитов (UnitTypeTable)
- **FactionProfileLoader** - загрузка профилей фракций из YAML

## Фракции

Фракции позволяют создавать асимметричный баланс без изменения движка.

### Определение фракции

Фракция задается через YAML файл:

```yaml
id: "rush"

startingEntities:
  - "Base"
  - "Worker"
  - "Worker"

allowedEntities:
  - "Worker"
  - "Light"
  - "Ranged"
  - "Base"
  - "Barracks"

statMultipliers:
  hp: 0.8           # Меньше здоровья (-20%)
  cost: 0.8         # Дешевле производство (-20%)
  moveTime: 0.7     # Быстрее движение (-30%)
  attackTime: 0.85  # Быстрее атака (-15%)
  attackRange: 1.0
  harvestTime: 0.9
```

### Встроенные фракции

#### 1. **default** - сбалансированная
- Стартовые юниты: Base + 1 Worker
- Все юниты доступны
- Стандартные характеристики

#### 2. **rush** - агрессивная
- Стартовые юниты: Base + 2 Workers
- Доступны: Worker, Light, Ranged (НЕТ Heavy)
- Быстрее (-30% moveTime), но слабее (-20% hp)

#### 3. **macro** - экономическая
- Стартовые юниты: Base + 3 Workers
- Все юниты доступны
- Медленнее (+20% moveTime), но сильнее (+30% hp)
- Быстрее сбор ресурсов (-30% harvestTime)

#### 4. **turtle** - оборонительная
- Стартовые юниты: Base + 1 Worker + 1 Light (защитник)
- Доступны: Worker, Ranged, Heavy (НЕТ Light после старта)
- Очень медленные (+40% moveTime), но очень живучие (+50% hp)
- Больше дальность атаки (+30% attackRange)

## Использование

### В коде

```java
// Загрузка фракций
FactionProfileLoader loader = new FactionProfileLoader("factions/");

// Получение фракции
FactionSpec rush = loader.getFaction("rush");

// Проверка наличия
if (loader.hasFaction("macro")) {
    // ...
}

// Валидация списка фракций
loader.validateFactions(List.of("rush", "macro", "turtle"));
```

### В конфигурации

```yaml
engineId: "microrts"

maps:
  - bases8x8
  - EightBasesWorkers16x12

factions:
  - default
  - rush
  - macro
  - turtle

bots:
  - bot-random
  - bot-rush

repeats: 5
```

## Интеграция с движком

### MicroRTS

`MicroRtsEngine` автоматически загружает и применяет фракции:

```java
public class MicroRtsEngine implements GameEngine {
    private final FactionProfileLoader factionLoader;
    
    public MicroRtsEngine() {
        this.factionLoader = new FactionProfileLoader("factions/");
    }
    
    private void applyFactions(
            PhysicalGameState pgs,
            UnitTypeTable utt,
            String factionIdA,
            String factionIdB) {
        // Загрузка и применение фракций
    }
}
```

### Текущая реализация

**✅ Реализовано:**
- Загрузка фракций из YAML
- Валидация спецификаций
- Логирование различий фракций
- 4 встроенные фракции

**⚠️ Частично реализовано:**
- Стартовые юниты (логируются, но не применяются к PhysicalGameState)
- Белый список юнитов (загружается, но не применяется к производству)

**🚧 TODO:**
- Применение стартовых юнитов через модификацию PhysicalGameState
- Применение множителей через модифицированный UnitTypeTable
- Ограничения на производство (allowedEntities) через перехват команд

### Почему не полностью реализовано?

Полное применение фракций требует:

1. **Модификация PhysicalGameState** - добавление/удаление юнитов при старте
2. **Клонирование UnitTypeTable** - создание версии с измененными характеристиками
3. **Перехват производства** - проверка allowedEntities при создании юнитов

Это сложные изменения, требующие глубокой интеграции с microRTS.

**Текущий подход** позволяет:
- Тестировать инфраструктуру загрузки ассетов
- Валидировать конфигурации
- Различать фракции по конфигурации (даже если не применяется к геймплею)

## Тестирование

```bash
# Unit тесты
mvn test -pl assets

# Интеграционный тест с фракциями
./run-microrts.sh run --config configs/experiment-factions.yaml --out runs
```

Результат:
- 320 матчей (2 bots × 2 maps × 4 factions × 4 factions × 5 repeats)
- Фракции загружены и залогированы
- Различия между фракциями видны в логах

## Структура модуля

```
assets/
├── pom.xml
├── src/main/java/
│   └── com/mycompany/rtsstand/assets/
│       ├── MapPackLoader.java           # Загрузка карт
│       ├── UnitSetLoader.java           # Загрузка UnitTypeTable
│       ├── FactionProfileLoader.java    # Загрузка фракций
│       └── package-info.java
├── src/main/resources/
│   └── factions/
│       ├── default.yaml                 # Стандартная фракция
│       ├── rush.yaml                    # Агрессивная
│       ├── macro.yaml                   # Экономическая
│       └── turtle.yaml                  # Оборонительная
└── src/test/java/
    └── com/mycompany/rtsstand/assets/
        └── FactionProfileLoaderTest.java
```

## Roadmap

### Краткосрочные улучшения
- [ ] Применение стартовых юнитов к PhysicalGameState
- [ ] Кеширование загруженных ассетов
- [ ] Поддержка пользовательских директорий с фракциями

### Долгосрочные улучшения
- [ ] Применение множителей через UnitTypeTable
- [ ] Ограничения производства через AI adapter
- [ ] Визуализация различий между фракциями
- [ ] Генератор фракций на основе параметров

## См. также

- [stand-core](../stand-core/README.md) - модели данных (FactionSpec)
- [engine-microrts](../engine-microrts/README.md) - интеграция с microRTS
- [configs/](../configs/) - примеры конфигураций с фракциями


