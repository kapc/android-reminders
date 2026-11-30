#!/usr/bin/env bash
# Create a local release keystore in the project root (gitignored).
set -euo pipefail

ROOT="$(cd "$(dirname "$0")/.." && pwd)"
KEYSTORE="${ROOT}/release-keystore.jks"
ALIAS="${KEY_ALIAS:-focus-reminders}"

if [[ -f "$KEYSTORE" ]]; then
  echo "Keystore already exists: $KEYSTORE"
  echo "Remove it first if you want a new one."
  exit 1
fi

echo "Creating release keystore at: $KEYSTORE"
echo "You will be prompted for passwords (remember them for keystore.properties)."
echo

keytool -genkeypair -v \
  -keystore "$KEYSTORE" \
  -alias "$ALIAS" \
  -keyalg RSA \
  -keysize 2048 \
  -validity 10000

echo
echo "Next:"
echo "  cp keystore.properties.example keystore.properties"
echo "  Edit keystore.properties with storeFile=release-keystore.jks and your passwords."
echo "  ./gradlew :app:assembleRelease"