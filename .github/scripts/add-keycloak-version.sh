#!/usr/bin/env bash
# Makes NEW the default Keycloak version, adding it as a supported build first when it is new
# (e.g. to finish a Dependabot minor bump). Usage: add-keycloak-version.sh 26.9.0
set -euo pipefail
cd "$(dirname "$0")/../.."

export new=$1 old latest
old=$(grep -m1 -oP '<keycloak.version>\K[0-9.]+' pom.xml)
latest=$(grep -oP '<id>keycloak-\K[0-9.]+(?=</id>)' pom.xml | sort -V | tail -1)

if ! grep -q "<id>keycloak-$new</id>" pom.xml; then
  # New build profile, copied from the latest one
  perl -0pi -e 's{(\s*<profile>\s*<id>keycloak-\Q$ENV{latest}\E</id>.*?</profile>)}{my $p = $1; (my $n = $p) =~ s/\Q$ENV{latest}\E/$ENV{new}/g; "$n$p"}se' pom.xml
  # Tests matrix is ascending, release matrix and version lists descending
  perl -pi -e 's/^(\s*- .)\Q$ENV{latest}\E(.)$/$1$ENV{latest}$2\n$1$ENV{new}$2/' .github/workflows/tests.yaml
  perl -pi -e 's/^(\s*- keycloak-)\Q$ENV{latest}\E$/$1$ENV{new}\n$1$ENV{latest}/' .github/workflows/release.yaml
  perl -pi -e 's/^(\s*\@echo "- )\Q$ENV{latest}\E\b(.*)$/$1$ENV{new}"\n$1$ENV{latest}$2/' justfile
  perl -pi -e 's/^- \Q$ENV{latest}\E\b(.*)$/- $ENV{new}\n- $ENV{latest}$1/' README.md
fi

# Default version: pom property and active profile, "(default)" markers, other default mentions
perl -0pi -e '
  s{\s*<activation><activeByDefault>true</activeByDefault></activation>}{}g;
  s{(<keycloak.version>)\Q$ENV{old}\E(</keycloak.version>)}{$1$ENV{new}$2};
  s{(<id>keycloak-\Q$ENV{new}\E</id>\s*<properties>.*?</properties>)}{$1\n            <activation><activeByDefault>true</activeByDefault></activation>}s;
' pom.xml
perl -pi -e 's/ \(default\)"/"/; s/^(\s*\@echo "- \Q$ENV{new}\E)"/$1 (default)"/; s/(KC_VERSION=")\Q$ENV{old}\E"/$1$ENV{new}"/' justfile
perl -pi -e 's/^(- [0-9.]+) \(default\)$/$1/; s/^- \Q$ENV{new}\E$/- $ENV{new} (default)/; s/(KC_VERSION=")\Q$ENV{old}\E"/$1$ENV{new}"/; s/(default Keycloak version \()\Q$ENV{old}\E\)/$1$ENV{new})/' README.md
perl -pi -e 's/\b\Q$ENV{old}\E\b/$ENV{new}/g' docker-compose.yaml tests/e2e/docker-compose.yaml

.github/scripts/check-keycloak-versions.sh
