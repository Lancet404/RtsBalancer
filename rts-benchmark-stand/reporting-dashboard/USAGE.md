# Использование Dashboard

## Быстрый старт

После запуска `OptimizationPipeline`, в директории `runs/<runId>/` автоматически создаётся `dashboard.html`.

```bash
# Откройте dashboard в браузере
open runs/2025-12-22T10-30-00_nsga2/dashboard.html

# Или на Linux/Windows
xdg-open runs/2025-12-22T10-30-00_nsga2/dashboard.html
start runs/2025-12-22T10-30-00_nsga2/dashboard.html
```

## Что показывает Dashboard

### Метрики (верхний блок)

- **Total Matches** — общее количество матчей SelfPlay
- **Pareto Solutions** — размер Pareto-фронта (недоминируемые решения)
- **Verifier Rejection** — процент кандидатов, отсеянных верификаторами
- **Static Fails** — количество отказов StaticVerifier
- **Uppaal Fails** — количество отказов UppaalVerifier (если включен)

### Графики

#### 1. Pareto Front: Fairness vs Diversity

Scatter plot недоминируемых решений:
- **Ось X**: Fairness (min) — |winrate - 0.5|
- **Ось Y**: Diversity (max) — разнообразие стратегий
- **Цвет**: APM Proxy (красный = высокий APM)
- **Tooltip**: параметры кандидата и метаданные

**Интерпретация**: 
- Левый верхний угол — идеальные решения (низкий fairness, высокий diversity)
- Цвет помогает оценить сложность игры (APM)

#### 2. Winrate Matrix

Bar chart winrate по ботам:
- Показывает процент побед каждого бота
- Идеальный баланс: все боты близки к 50%

**Интерпретация**:
- Если один бот доминирует (>60%), баланс нарушен
- Если все боты ~50%, баланс хороший

#### 3. Match Duration Distribution

Histogram длительности матчей:
- Показывает распределение длительности игр
- Помогает выявить слишком короткие/длинные матчи

**Интерпретация**:
- Узкое распределение — предсказуемая длительность
- Широкое распределение — высокая вариативность
- Пики на краях — возможные проблемы (мгновенные победы, зависания)

#### 4. APM Comparison

Bar chart среднего APM по ботам:
- APM (Actions Per Minute) — прокси сложности игры
- Сравнивает нагрузку на разных ботов

**Интерпретация**:
- Высокий APM — сложная, динамичная игра
- Низкий APM — простая, статичная игра
- Большая разница между ботами — асимметричный баланс

#### 5. Diversity by Usage

Bar chart частоты использования юнитов/стратегий:
- Показывает, какие юниты/стратегии используются чаще
- Помогает оценить разнообразие мета-игры

**Интерпретация**:
- Равномерное распределение — хорошее разнообразие
- Доминирование 1-2 юнитов — узкая мета
- Если данные недоступны, показывается "not available"

## Структура данных

### pareto.json (обязателен)

```json
[
  {
    "parameters": {
      "values": { "x": 0.5, "y": 0.7 }
    },
    "objectives": {
      "values": [0.1, 0.8, 5.0, 100.0]
    },
    "verification": {
      "ok": true,
      "backend": "static",
      "violations": [],
      "metrics": {}
    },
    "metadata": {
      "seed": "123"
    }
  }
]
```

### summary.json (опционально)

```json
{
  "runId": "2025-12-22T10-30-00_nsga2",
  "totalMatches": 1000,
  "winrates": { "botA": 0.52, "botB": 0.48 },
  "totalWins": { "botA": 520, "botB": 480 },
  "avgDuration": 155.3,
  "medianDuration": 152.0,
  "p95Duration": 210.0,
  "avgApm": { "botA": 12.5, "botB": 11.2 },
  "diversityMetrics": {
    "Worker": 45.0,
    "Base": 25.0,
    "Barracks": 15.0
  },
  "config": {
    "seed": 123,
    "populationSize": 40
  }
}
```

### verifier_report.json (опционально)

```json
{
  "totalCandidates": 800,
  "staticFails": 180,
  "uppaalFails": 45,
  "passed": 575,
  "topStaticFailReasons": {
    "hp.positive": 60,
    "speed.limit": 50
  },
  "topUppaalFailReasons": {
    "deadlock": 25
  },
  "failExamples": [
    "x=0.05,y=0.1",
    "x=0.95,y=0.95"
  ]
}
```

### matches.csv (опционально)

```csv
botA,botB,winner,duration,apmA,apmB
botA,botB,botA,150,12.5,10.2
botA,botB,botB,145,11.8,11.0
botA,botB,DRAW,160,13.0,10.5
```

## Генерация вручную

Если нужно создать dashboard для существующего run:

```java
import com.mycompany.rtsstand.dashboard.DashboardGenerator;
import java.nio.file.Path;

Path runDir = Path.of("runs/2025-12-22T10-30-00_nsga2");
DashboardGenerator.generate(runDir);
```

Или через CLI (если добавить команду):

```bash
java -jar rts-stand.jar dashboard runs/2025-12-22T10-30-00_nsga2
```

## Troubleshooting

### Dashboard не создаётся

1. Проверьте, что `pareto.json` существует в `runDir`
2. Проверьте логи pipeline на ошибки генерации
3. Убедитесь, что `reporting-dashboard` в classpath

### Графики не отображаются

1. Проверьте консоль браузера на ошибки JavaScript
2. Убедитесь, что есть доступ к CDN Chart.js (требуется интернет)
3. Проверьте формат JSON-данных (должен быть валидным)

### "Not available" для некоторых графиков

Это нормально, если соответствующие данные отсутствуют:
- **Winrate Matrix**: требуется `summary.json` с `winrates`
- **Duration Distribution**: требуется `matches.csv`
- **APM Comparison**: требуется `summary.json` с `avgApm`
- **Diversity by Usage**: требуется `summary.json` с `diversityMetrics`

### Медленная загрузка

1. Уменьшите размер `pareto.json` (топ-N решений)
2. Уменьшите количество строк в `matches.csv`
3. Используйте локальную копию Chart.js вместо CDN

## Кастомизация

### Изменение цветовой схемы

Отредактируйте `<style>` секцию в `DashboardGenerator.buildHtml()`:

```css
body {
    background: #1e1e1e;  /* Тёмная тема */
    color: #e0e0e0;
}
```

### Добавление новых графиков

1. Добавьте `<div class="chart-card">` в HTML-шаблон
2. Создайте функцию `renderNewChart()` в JavaScript
3. Вызовите её в блоке инициализации

### Экспорт в PDF

Используйте headless браузер:

```bash
# Chrome
google-chrome --headless --print-to-pdf=dashboard.pdf dashboard.html

# Puppeteer (Node.js)
node -e "const puppeteer = require('puppeteer'); (async () => { const browser = await puppeteer.launch(); const page = await browser.newPage(); await page.goto('file://' + process.cwd() + '/dashboard.html'); await page.pdf({ path: 'dashboard.pdf', format: 'A4' }); await browser.close(); })();"
```

