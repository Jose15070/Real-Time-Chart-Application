#!/bin/zsh
set -e

PROJECT_DIR="$(cd "$(dirname "$0")" && pwd)"
JAVA_HOME="${JAVA_HOME:-/Library/Java/JavaVirtualMachines/jdk-21.jdk/Contents/Home}"
JAVAC="$JAVA_HOME/bin/javac"
JAVA="$JAVA_HOME/bin/java"
CLASSES="$PROJECT_DIR/target/classes"

echo "Building FLAMES Chat Application..."
mkdir -p "$CLASSES" "$PROJECT_DIR/data"
find "$PROJECT_DIR/src/main/java/com/flames" -name "*.java" -print0 | xargs -0 "$JAVAC" -d "$CLASSES"
cp -R "$PROJECT_DIR/src/main/resources/web" "$CLASSES/"

echo ""
echo "Starting FLAMES..."
echo "Direct link: http://localhost:8080"
echo ""

cd "$PROJECT_DIR"
"$JAVA" -cp "$CLASSES" com.flames.Main
