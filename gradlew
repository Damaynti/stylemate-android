#!/bin/sh
# Gradle wrapper для macOS/Linux: запускает gradle-wrapper.jar.
if [ -n "$JAVA_HOME" ]; then
  JAVA="$JAVA_HOME/bin/java"
else
  JAVA="java"
fi
DIR=$(cd "$(dirname "$0")" && pwd)
exec "$JAVA" -classpath "$DIR/gradle/wrapper/gradle-wrapper.jar" org.gradle.wrapper.GradleWrapperMain "$@"
