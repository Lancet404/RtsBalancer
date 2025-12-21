# microRTS Setup Guide

Этот документ описывает, как подключить microRTS к проекту.

## Вариант 1: Git Submodule (Рекомендуется)

```bash
# Добавить microRTS как submodule
cd rts-benchmark-stand
git submodule add https://github.com/santiontanon/microrts.git third_party/microrts
git submodule update --init --recursive

# Собрать microRTS
cd third_party/microrts
./gradlew build
```

## Вариант 2: Локальная установка

```bash
# Клонировать microRTS отдельно
cd ..
git clone https://github.com/santiontanon/microrts.git
cd microrts
./gradlew build

# Установить в локальный Maven репозиторий
mvn install:install-file \
  -Dfile=build/libs/microrts.jar \
  -DgroupId=com.github.santiontanon \
  -DartifactId=microrts \
  -Dversion=1.0.0 \
  -Dpackaging=jar
```

## Вариант 3: JitPack (если доступен)

Добавить в `engine-microrts/pom.xml`:

```xml
<repositories>
    <repository>
        <id>jitpack.io</id>
        <url>https://jitpack.io</url>
    </repository>
</repositories>

<dependency>
    <groupId>com.github.santiontanon</groupId>
    <artifactId>microrts</artifactId>
    <version>master-SNAPSHOT</version>
</dependency>
```

## Проверка установки

```bash
cd rts-benchmark-stand/engine-microrts
mvn test -Dtest=MicroRtsEngineTest
```

## Структура после установки

```
rts-benchmark-stand/
├── third_party/
│   └── microrts/          # git submodule
│       ├── src/
│       ├── build/
│       └── ...
└── engine-microrts/
    └── pom.xml            # зависимость на microrts
```

## Примечания

- microRTS требует Java 11+
- Для headless запуска не нужен GUI
- Карты находятся в `microrts/maps/`
- Unit types в `microrts/data/utt/`

