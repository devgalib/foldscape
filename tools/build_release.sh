#!/usr/bin/env bash
# Builds the signed release APK and its checksum into release/. Used by the release workflow.
# Takes the key from KEYSTORE_BASE64, KEYSTORE_PASSWORD, KEY_ALIAS and KEY_PASSWORD.
set -euo pipefail
cd "$(dirname "$0")/.."

for name in KEYSTORE_BASE64 KEYSTORE_PASSWORD KEY_ALIAS KEY_PASSWORD; do
  [ -n "${!name:-}" ] || { echo "$name is not set" >&2; exit 1; }
done
if [ -e keystore.properties ]; then
  echo "keystore.properties exists already, so ./gradlew :app:assembleRelease signs without this script" >&2
  exit 1
fi

umask 077
trap 'rm -f release.keystore keystore.properties' EXIT
printf '%s' "$KEYSTORE_BASE64" | base64 --decode > release.keystore
# In a properties file a backslash starts an escape.
escape() { printf '%s' "${1//\\/\\\\}"; }
{
  echo "storeFile=release.keystore"
  echo "storePassword=$(escape "$KEYSTORE_PASSWORD")"
  echo "keyAlias=$(escape "$KEY_ALIAS")"
  echo "keyPassword=$(escape "$KEY_PASSWORD")"
} > keystore.properties

# The configuration cache would write the passwords to disk.
./gradlew :app:assembleRelease --no-configuration-cache

version=$(sed -n 's/.*versionName = "\(.*\)".*/\1/p' app/build.gradle.kts)
umask 022
mkdir -p release
cp app/build/outputs/apk/release/app-release.apk "release/foldscape-$version.apk"
(cd release && sha256sum "foldscape-$version.apk" > "foldscape-$version.apk.sha256")
