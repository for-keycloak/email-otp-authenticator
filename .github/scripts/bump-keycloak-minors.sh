#!/usr/bin/env bash
# Moves supported Keycloak versions to the latest patch of their minor published on Maven Central.
# Usage: bump-keycloak-minors.sh [26.8]   (all supported minors when omitted)
set -euo pipefail
cd "$(dirname "$0")/../.."

only=${1:-}
supported=$(grep -oP '<id>keycloak-\K[0-9.]+(?=</id>)' pom.xml)
published=$(curl -fsS https://repo1.maven.org/maven2/org/keycloak/keycloak-services/maven-metadata.xml |
  grep -oP '<version>\K[0-9]+\.[0-9]+\.[0-9]+(?=</version>)')
found=0

for old in $supported; do
  minor=${old%.*}
  if [ -n "$only" ] && [ "$only" != "$minor" ]; then continue; fi
  found=1
  new=$(grep -F "$minor." <<<"$published" | grep -x "${minor//./\\.}\.[0-9]*" | sort -V | tail -1)
  if [ "$old" = "$new" ]; then
    echo "$old is the latest $minor"
  else
    echo "$old -> $new"
    just bump-keycloak "$old" "$new"
  fi
done

if [ "$found" -eq 0 ]; then
  echo "Keycloak $only is not a supported minor, supported versions: "$supported
  exit 1
fi
