#!/bin/sh
# Apache Maven Wrapper startup script.

BASEDIR=$(CDPATH= cd -- "$(dirname -- "$0")" && pwd)
WRAPPER_JAR="$BASEDIR/.mvn/wrapper/maven-wrapper.jar"

if [ ! -f "$WRAPPER_JAR" ]; then
  echo "Maven Wrapper jar not found: $WRAPPER_JAR" >&2
  echo "Download it from the wrapperUrl configured in .mvn/wrapper/maven-wrapper.properties" >&2
  exit 1
fi

exec java "-Dmaven.multiModuleProjectDirectory=$BASEDIR" -cp "$WRAPPER_JAR" org.apache.maven.wrapper.MavenWrapperMain "$@"
