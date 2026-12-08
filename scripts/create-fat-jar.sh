#!/bin/bash
# Create a shaded/fat JAR containing API + Core + Storage functionality
# This serves as the universal plugin core

BASE_DIR="$(pwd)"
API_DIR="$BASE_DIR/api/build/libs/api.jar"
CORE_DIR="$BASE_DIR/core/build/libs/core.jar"
STORAGE_DIR="$BASE_DIR/storage/build/libs/storage.jar"
OUTPUT="$BASE_DIR/HyperFactions-Universal-1.0.0.jar"

echo "Creating universal fat JAR..."

# Create temporary directory
TMP_DIR=$(mktemp -d)
TMP_CLASSES="$TMP_DIR/classes"

# Extract API classes
mkdir -p "$TMP_CLASSES"
jar xf "$API_DIR" -C "$TMP_CLASSES"

# Extract Core classes
jar xf "$CORE_DIR" -C "$TMP_CLASSES"

# Extract Storage classes
jar xf "$STORAGE_DIR" -C "$TMP_CLASSES"

# Add resource files from API
cp -r "$BASE_DIR/api/src/main/resources/"* "$TMP_CLASSES/" 2>/dev/null || true

# Add META-INF
mkdir -p "$TMP_CLASSES/META-INF"
echo "Manifest-Version: 1.0
Created-By: HyperFactions v1.0.0
Universal Plugin Core" > "$TMP_CLASSES/META-INF/MANIFEST.MF"

# Create the fat JAR
jar cfm "$OUTPUT" "$TMP_CLASSES/META-INF/MANIFEST.MF" -C "$TMP_CLASSES" .

# Clean up
rm -rf "$TMP_DIR"

echo "Created: $OUTPUT"
ls -la "$OUTPUT"
