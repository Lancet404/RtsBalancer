#!/bin/bash
# Скрипт запуска RTS Benchmark Stand с microRTS

# Устанавливаем Java 21
export JAVA_HOME=$(/usr/libexec/java_home -v 21)

# Директория проекта
PROJECT_DIR="$(cd "$(dirname "$0")" && pwd)"

# Путь к библиотекам microRTS
MICRORTS_LIB="$PROJECT_DIR/microrts-engine/lib"

# Проверка наличия jar файлов
if [ ! -f "$MICRORTS_LIB/jdom.jar" ]; then
    echo "ERROR: microRTS библиотеки не найдены в: $MICRORTS_LIB"
    echo "Пожалуйста, соберите проект: mvn clean install -s .mvn/settings.xml"
    exit 1
fi

# Classpath
CLASSPATH="$PROJECT_DIR/cli/target/rts-stand.jar"
CLASSPATH="$CLASSPATH:$MICRORTS_LIB/jdom.jar"
CLASSPATH="$CLASSPATH:$MICRORTS_LIB/minimal-json-0.9.4.jar"
CLASSPATH="$CLASSPATH:$MICRORTS_LIB/weka.jar"

# Запуск с Java 21
"$JAVA_HOME/bin/java" -cp "$CLASSPATH" com.mycompany.rtsstand.cli.Main "$@"

