user := "osakasfavoritedev"
project := "eveindy"

git_hash := `git rev-parse --short HEAD`

# Default recipe
default:
    @just -l

# Launch dev containers and enable watch
dev:
    docker compose -f compose.yaml -f compose.dev.yaml up -d

# Pull latest and start prod containers
prod:
    docker compose -f compose.yaml -f compose.prod.yaml pull
    # --wait fails the command if a container isn't healthy (or running, if it has no health check) within the timeout
    docker compose -f compose.yaml -f compose.prod.yaml up -d --wait --wait-timeout 120

# Build the frontend for arm64 and amd64 then push both  
build-frontend:
    cd {{project}}-frontend && \
    docker buildx build \
        --platform linux/amd64,linux/arm64 \
        -t {{user}}/{{project}}-frontend:{{git_hash}} \
        -t {{user}}/{{project}}-frontend:latest \
        --push .

# Build the backend for arm64 and amd64 then push both  
build-backend:
    cd {{project}}-backend && ./mvnw clean verify jib:build -Djib.to.tags=latest,{{git_hash}}

# Creates an image for the backend without pushing
local-backend:
    cd {{project}}-backend && ./mvnw -Plocal clean verify jib:dockerBuild

# Build for both the frontend and backend 
build-both: build-frontend build-backend
    echo "Building and pushing both"

# Run backend tests the same way the PR workflow does
test-backend:
    [ -f sde/eve.db ] || just update-sde
    cd {{project}}-backend && ./mvnw clean verify

start-backend:
    cd {{project}}-backend && ./mvnw spring-boot:run "-Dspring-boot.run.profiles=dev" "-Dspring-boot.run.jvmArguments=--enable-native-access=ALL-UNNAMED"

# Download the latest SDE from Fuzzwork and swap it in
update-sde:
    mkdir -p sde
    curl -fsS https://www.fuzzwork.co.uk/dump/latest-sqlite.db.gz | gunzip > sde/eve.db.tmp
    mv sde/eve.db.tmp sde/eve.db