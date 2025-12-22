#!/bin/bash

# Скрипт для запуска optimize команды с microRTS

cd "$(dirname "$0")"

export JAVA_HOME=$(/usr/libexec/java_home -v 21)
export PATH="$JAVA_HOME/bin:$PATH"

echo "Построение classpath..."
# Получаем полный classpath от Maven
CP=$(mvn -q -pl cli dependency:build-classpath -Dmdep.outputFile=/dev/stdout)

# Добавляем target/classes всех модулей
CP="$CP:cli/target/classes"
CP="$CP:stand-core/target/classes"
CP="$CP:engine-api/target/classes"
CP="$CP:engine-microrts/target/classes"
CP="$CP:microrts-engine/target/classes"
CP="$CP:assets/target/classes"
CP="$CP:bots-api/target/classes"
CP="$CP:bots-builtin/target/classes"
CP="$CP:balance-ir/target/classes"
CP="$CP:tournament/target/classes"
CP="$CP:metrics/target/classes"
CP="$CP:runner/target/classes"
CP="$CP:reporting/target/classes"
CP="$CP:model-extractor/target/classes"
CP="$CP:verifier-api/target/classes"
CP="$CP:verifier-static/target/classes"
CP="$CP:verifier-uppaal/target/classes"
CP="$CP:optimizer/target/classes"
CP="$CP:reporting-dashboard/target/classes"
CP="$CP:pipeline/target/classes"

# Добавляем microRTS библиотеки (system scope)
CP="$CP:microrts-engine/lib/jdom.jar"
CP="$CP:microrts-engine/lib/minimal-json-0.9.4.jar"
CP="$CP:microrts-engine/lib/weka.jar"

echo "Запуск optimize с microRTS..."
java -cp "$CP" com.mycompany.rtsstand.cli.Main optimize "$@"
