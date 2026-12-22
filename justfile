set quiet

# Default recipe to display help information
[private]
default:
  just --list --unsorted

# Build the docker image
[private]
[no-exit-message]
build-docker:
    docker build --file="infra/Dockerfile" --tag="keycloak-spi-plugin" .

# Build the project with default Keycloak version
[no-exit-message]
build: build-docker
    docker run --rm --volume="${PWD}:/opt/maven" keycloak-spi-plugin mvn -B clean package

# Run unit tests
[no-exit-message]
test: build-docker
    docker run --rm --volume="${PWD}:/opt/maven" keycloak-spi-plugin mvn -B test -DskipTests=false

# Build for a specific Keycloak version
build-version VERSION: build-docker
    docker run --rm --volume="${PWD}:/opt/maven" keycloak-spi-plugin mvn -B clean package -P keycloak-{{VERSION}}

# Start Keycloak with the authenticator
up:
    docker compose up

# Stop Keycloak and clean up
down:
    docker compose down

# Watch the Keycloak logs
logs:
    docker compose logs -f keycloak

# Start a shell in the Keycloak container
shell:
    docker compose exec keycloak bash

# List all available Keycloak versions
versions:
    @echo "Supported Keycloak versions:"
    @echo "- 26.8.4 (default)"
    @echo "- 26.7.5"
    @echo "- 26.6.4"
    @echo "- 26.5.7"
    @echo "- 26.4.7"
    @echo "- 26.3.5"

# Replace a Keycloak version everywhere it is referenced (e.g. to finish a Dependabot bump)
bump-keycloak OLD NEW:
    perl -pi -e 's/\b\Q{{OLD}}\E\b/{{NEW}}/g' pom.xml justfile README.md docker-compose.yaml tests/e2e/docker-compose.yaml .github/workflows/tests.yaml .github/workflows/release.yaml
    .github/scripts/check-keycloak-versions.sh

# Make a Keycloak version the default, adding its build first if it is new (e.g. to finish a Dependabot minor bump)
add-keycloak NEW:
    .github/scripts/add-keycloak-version.sh {{NEW}}

# Bump one supported minor to its latest patch (e.g. 26.8)
bump-keycloak-minor MINOR:
    .github/scripts/bump-keycloak-minors.sh {{MINOR}}

# Bump every supported minor to its latest patch
bump-keycloak-all:
    .github/scripts/bump-keycloak-minors.sh

# Drop a supported Keycloak version
remove-keycloak VERSION:
    .github/scripts/remove-keycloak-version.sh {{VERSION}}

# Check that every Keycloak version reference matches the pom.xml build profiles
check-keycloak:
    .github/scripts/check-keycloak-versions.sh

# Run E2E tests (optionally specify a file pattern, requires test-e2e-setup if FILE is provided)
test-e2e KC_VERSION="26.8.4" FILE="": (build-version KC_VERSION)
    #!/usr/bin/env bash
    cd tests/e2e
    if [ -z "{{FILE}}" ]; then
        KC_VERSION={{KC_VERSION}} docker compose --profile test up --build --abort-on-container-exit --exit-code-from test-runner; rc=$?
        KC_VERSION={{KC_VERSION}} docker compose --profile test down
        exit $rc
    else
        docker compose run --rm test-runner npx playwright test {{FILE}}
    fi

# Start test infrastructure only (for debugging or running specific tests)
test-e2e-setup KC_VERSION="26.8.4": (build-version KC_VERSION)
    cd tests/e2e && KC_VERSION={{KC_VERSION}} docker compose up -d --wait

# Stop test containers
test-e2e-down:
    cd tests/e2e && docker compose --profile test down
