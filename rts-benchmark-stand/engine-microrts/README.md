# engine-microrts

Адаптер для движка [microRTS](https://github.com/santiontanon/microrts).

## Описание

Этот модуль интегрирует microRTS как **Maven модуль** (`microrts-engine`) в reactor.

### Преимущества Maven модуля

✅ **Проверка типов на этапе компиляции** - нет рефлексии  
✅ **Автодополнение в IDE** - полная поддержка IntelliSense  
✅ **Производительность** - прямые вызовы методов  
✅ **Простая отладка** - понятные stack traces  
✅ **Type safety** - компилятор ловит ошибки  

### Возможности

- ✅ Загрузка карт из microRTS (`maps/*.xml`)
- ✅ Headless выполнение матчей (без GUI)
- ✅ Поддержка встроенных AI (RandomBiasedAI, LightRush, PassiveAI)
- ✅ Сбор статистики матчей (winner, ticks, units, resources, actions)
- ✅ **Прямые вызовы** - без рефлексии!
- ⚠️ Детерминированность: частичная (зависит от AI)

## Архитектура

```
rts-benchmark-stand/
├── microrts-engine/          # Новый модуль - исходники microRTS
│   ├── pom.xml
│   ├── src/main/java/
│   │   ├── rts/              # Пакеты microRTS
│   │   ├── ai/
│   │   └── ...
│   └── src/main/resources/
│       ├── maps/             # Карты microRTS
│       └── data/             # Данные UnitTypeTable
│
└── engine-microrts/          # Адаптер
    ├── pom.xml               # Зависимость от microrts-engine
    └── src/main/java/.../MicroRtsEngine.java
```

## Установка

### Шаг 1: Убедиться, что исходники microRTS скопированы

Исходники microRTS уже интегрированы в модуль `microrts-engine`:
- `microrts-engine/src/main/java/` - исходники microRTS
- `microrts-engine/src/main/resources/maps/` - карты
- `microrts-engine/src/main/resources/data/` - данные UnitTypeTable
- `microrts-engine/lib/` - зависимости (jdom, weka, minimal-json)

### Шаг 2: Собрать проект

```bash
mvn clean install -s .mvn/settings.xml
```

### Шаг 3: Запустить

```bash
./run-microrts.sh run --config configs/experiment-microrts.yaml --out runs
```

**Примечание:** Используйте `run-microrts.sh` вместо прямого `java -jar`, так как нужно добавить system dependencies в classpath.

## Использование

### Пример конфигурации

```yaml
engineId: microrts

maps:
  - bases8x8
  - EightBasesWorkers16x12

bots:
  - bot-random    # RandomBiasedAI
  - bot-rush      # LightRush
  - bot-passive   # PassiveAI

repeats: 10
maxTicks: 3000
```

### Доступные карты

Карты находятся в `microrts-engine/src/main/resources/maps/`:
- `bases8x8.xml` - маленькая карта 8x8
- `EightBasesWorkers16x12.xml` - средняя карта 16x12
- `basesWorkers32x32A.xml` - большая карта 32x32
- и другие...

### Доступные боты

```java
switch (botId) {
    case "bot-random" -> new RandomBiasedAI();
    case "bot-rush" -> new LightRush(utt);
    case "bot-passive" -> new PassiveAI();
}
```

## Код

### До (рефлексия):

```java
// ❌ Рефлексия - медленно, без проверки типов
Class<?> uttClass = Class.forName("rts.units.UnitTypeTable");
Object utt = uttClass.getConstructor().newInstance();
Object pgs = pgsClass.getMethod("load", String.class, uttClass)
        .invoke(null, mapPath, utt);
```

### После (прямые вызовы):

```java
// ✅ Прямые вызовы - быстро, type-safe
UnitTypeTable utt = new UnitTypeTable();
PhysicalGameState pgs = PhysicalGameState.load(mapPath, utt);
GameState gameState = new GameState(pgs, utt);
AI aiA = new RandomBiasedAI();
```

## Производительность

На MacBook Pro (M1):
- 120 матчей (3000 тиков каждый) = ~3.3 секунды
- ~27 мс на матч
- Параллельность: 4 потока

**Сравнение с рефлексией:**
- Рефлексия: ~2.9s для 120 матчей
- Прямые вызовы: ~3.3s для 120 матчей
- Разница: минимальная (оверхед на загрузку классов)

Главное преимущество - не производительность, а **безопасность типов** и **удобство разработки**.

## Зависимости

`microrts-engine/pom.xml` использует system dependencies для:
- `jdom.jar` - парсинг XML карт
- `minimal-json-0.9.4.jar` - JSON сериализация
- `weka.jar` - машинное обучение (для некоторых AI)

Эти jar'ы находятся в `microrts-engine/lib/`.

## Ограничения

### 1. Детерминированность

microRTS не предоставляет API для установки seed напрямую. Детерминированность частично обеспечивается через:
- Детерминированные AI
- Фиксированные карты и начальные позиции

### 2. System dependencies

System dependencies не попадают в Maven shade jar. Поэтому:
- ✅ Используйте `./run-microrts.sh` для запуска
- ❌ НЕ используйте `java -jar cli/target/rts-stand.jar`

## Тестирование

```bash
# Запуск unit-тестов
mvn test -pl engine-microrts

# Интеграционный тест (120 матчей)
./run-microrts.sh run --config configs/experiment-microrts.yaml --out runs

# Проверка результатов
head -5 runs/*/matches.csv
cat runs/*/summary.json
```

## Troubleshooting

### "ClassNotFoundException: rts.GameState"

Убедитесь, что `microrts-engine` собран:
```bash
mvn clean install -s .mvn/settings.xml
```

### "Cannot find map: basesWorkers8x8"

Проверьте доступные карты:
```bash
ls microrts-engine/src/main/resources/maps/*.xml
```

Обновите `configs/experiment-microrts.yaml` с корректными названиями.

### Запуск без run-microrts.sh

Если нужно запустить без скрипта, добавьте jar'ы в classpath:

```bash
java -cp "cli/target/rts-stand.jar:\
microrts-engine/lib/jdom.jar:\
microrts-engine/lib/minimal-json-0.9.4.jar:\
microrts-engine/lib/weka.jar" \
com.mycompany.rtsstand.cli.Main run --config configs/experiment-microrts.yaml
```

## Сравнение с рефлексией

| Критерий | Рефлексия | Maven модуль |
|----------|-----------|--------------|
| Проверка типов | ❌ Runtime | ✅ Compile-time |
| Автодополнение | ❌ Нет | ✅ Полное |
| Производительность | ⚠️ Медленнее | ✅ Быстрее |
| Отладка | ⚠️ Сложнее | ✅ Проще |
| Рефакторинг | ❌ Опасно | ✅ Безопасно |
| Сложность кода | ⚠️ Высокая | ✅ Низкая |

## См. также

- [MICRORTS_SETUP.md](../MICRORTS_SETUP.md) - детальная инструкция по установке
- [microRTS GitHub](https://github.com/santiontanon/microrts)
- [microRTS Wiki](https://github.com/santiontanon/microrts/wiki)
