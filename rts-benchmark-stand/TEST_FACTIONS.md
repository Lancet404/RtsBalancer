# Тест кастомных юнитов фракций

## Реализованные фракции

### 1. Rush Faction
**Философия**: Быстрая агрессия, слабые юниты, быстрое производство

**Уникальные юниты:**
- `RushBase` - база с быстрым производством (150 тиков вместо 250)
- `RushWorker` - быстрый рабочий (moveTime=6, harvestTime=15)
- `RushBarracks` - казармы с очень быстрым производством (120 тиков)
- `RushScout` - разведчик (moveTime=4, sightRadius=6, hp=1)
- `RushRaider` - налетчик (damage=2-3, attackTime=6, hp=2)

**Характеристики:**
- Стартовые ресурсы: 5 золота
- Стартовые юниты: RushBase + RushWorker
- Фокус: скорость, мобильность, ранняя агрессия

### 2. Macro Faction
**Философия**: Экономика и мощные юниты, медленное производство

**Уникальные юниты:**
- `MacroBase` - прочная база (hp=15, produceTime=250)
- `MacroWorker` - эффективный рабочий (harvestAmount=2)
- `MacroBarracks` - медленные казармы (produceTime=200)
- `MacroHarvester` - специализированный сборщик (harvestAmount=3, harvestTime=10)
- `MacroTank` - мощный танк (hp=8, damage=4-6, attackRange=2, moveTime=15)

**Характеристики:**
- Стартовые ресурсы: 10 золота
- Стартовые юниты: MacroBase + 2 MacroWorkers
- Фокус: экономика, мощные юниты, поздняя игра

### 3. Turtle Faction
**Философия**: Оборона, крепкие юниты, статичная игра

**Уникальные юниты:**
- `TurtleBase` - очень прочная база (hp=20)
- `TurtleWorker` - медленный но крепкий (hp=3, moveTime=12)
- `TurtleBarracks` - прочные казармы (hp=8)
- `TurtleWall` - оборонительная стена (hp=10, cost=1)
- `TurtleTower` - оборонительная башня (hp=12, damage=3-5, attackRange=3, sightRadius=6)
- `TurtleDefender` - медленный танк (hp=6, damage=2-4, moveTime=14)

**Характеристики:**
- Стартовые ресурсы: 8 золота
- Стартовые юниты: TurtleBase + TurtleWorker + TurtleWall
- Фокус: оборона, выживание, контроль территории

## Ключевые различия

### Скорость производства
- Rush: 120-150 тиков (самая быстрая)
- Macro: 200-250 тиков (медленная)
- Turtle: 180-200 тиков (средняя)

### Скорость движения
- Rush: 4-6 тиков (очень быстрая)
- Macro: 10-15 тиков (медленная)
- Turtle: 12-14 тиков (очень медленная)

### Прочность юнитов
- Rush: 1-3 HP (слабые)
- Macro: 2-8 HP (средние-сильные)
- Turtle: 3-20 HP (очень прочные)

### Урон
- Rush: 1-3 (низкий)
- Macro: 2-6 (высокий)
- Turtle: 2-5 (средний)

### Экономика
- Rush: harvestAmount=1, harvestTime=15 (быстрый но малый сбор)
- Macro: harvestAmount=2-3, harvestTime=10-20 (эффективный сбор)
- Turtle: harvestAmount=1, harvestTime=25 (медленный сбор)

## Техническая реализация

1. **CustomUnitDef** (`stand-core`) - определение кастомного юнита со всеми параметрами
2. **FactionSpec** (`stand-core`) - расширен для поддержки списка `customUnits`
3. **FactionProfileLoader** (`assets`) - загружает фракции из YAML с валидацией
4. **MicroRtsEngine** (`engine-microrts`) - создает объединенный UnitTypeTable из юнитов обеих фракций
5. **Применение фракций** - стартовые юниты размещаются на карте согласно спецификации фракции

## Проверка различий

```bash
# Загрузка фракций
cd rts-benchmark-stand
mvn test -s .mvn/settings.xml -pl assets -q

# Результат: 3 фракции загружены, каждая с уникальными юнитами
# - Rush: 6 уникальных юнитов (Resource, RushBase, RushWorker, RushBarracks, RushScout, RushRaider)
# - Macro: 6 уникальных юнитов (Resource, MacroBase, MacroWorker, MacroBarracks, MacroHarvester, MacroTank)
# - Turtle: 7 уникальных юнитов (Resource, TurtleBase, TurtleWorker, TurtleBarracks, TurtleWall, TurtleTower, TurtleDefender)
```

## Критерий выполнения

✅ **Выполнено**: Можно описать 3 фракции (RushFaction, MacroFaction, TurtleFaction), и они реально отличаются:
- Разные стартовые юниты
- Разные доступные юниты
- Уникальные характеристики (скорость, HP, урон, экономика)
- Каждая фракция имеет свой уникальный набор юнитов с собственными стат блоками

## Примечания

- Полная интеграция с геймплеем microRTS требует дополнительной работы по адаптации AI и игровой логики
- Текущая реализация демонстрирует систему кастомных юнитов и загрузку фракций
- Фракции успешно загружаются, валидируются и различаются по всем ключевым параметрам


