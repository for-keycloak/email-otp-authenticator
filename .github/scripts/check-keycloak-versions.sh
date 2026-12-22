#!/usr/bin/env bash
# Fails when a Keycloak version in the repo is not one of the pom.xml build profiles,
# e.g. after a Dependabot bump that only touched one file. Fix with `just bump-keycloak` or `just add-keycloak`.
set -euo pipefail
cd "$(dirname "$0")/../.."

files=(pom.xml justfile README.md docker-compose.yaml tests/e2e/docker-compose.yaml
  .github/workflows/tests.yaml .github/workflows/release.yaml)
version_re='\b[0-9]{2}\.[0-9]+\.[0-9]+\b'

profiles=$(grep -oP '<id>keycloak-\K[0-9.]+(?=</id>)' pom.xml)
default=$(grep -m1 -oP '<keycloak.version>\K[0-9.]+' pom.xml)
errors=0

while IFS=: read -r file line version; do
  if ! grep -qxF "$version" <<<"$profiles"; then
    echo "::error file=$file,line=$line::Keycloak $version is not a build profile in pom.xml"
    errors=1
  fi
done < <(grep -noE "$version_re" "${files[@]}")

for file in docker-compose.yaml tests/e2e/docker-compose.yaml; do
  while IFS=: read -r line version; do
    if [ "$version" != "$default" ]; then
      echo "::error file=$file,line=$line::Keycloak $version should be the pom.xml default $default"
      errors=1
    fi
  done < <(grep -noE "$version_re" "$file")
done

for version in $profiles; do
  for file in .github/workflows/tests.yaml .github/workflows/release.yaml; do
    if ! grep -qwF "$version" "$file"; then
      echo "::error file=$file::Keycloak $version (pom.xml profile) is missing from the matrix"
      errors=1
    fi
  done
done

if [ "$errors" -ne 0 ]; then
  echo "Keycloak versions are out of sync. Run: just bump-keycloak OLD NEW (patch) or just add-keycloak NEW (new minor or major)"
  exit 1
fi
echo "Keycloak versions in sync, default $default"
