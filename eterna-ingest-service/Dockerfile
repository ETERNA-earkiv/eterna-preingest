ARG NODE_IMAGE=node:20-alpine
ARG MAVEN_IMAGE=maven:3.9-eclipse-temurin-21
ARG JRE_IMAGE=eclipse-temurin:21-jre-alpine

# ─── Steg 1: Bygg React UI ───────────────────────────────────────────────────
FROM ${NODE_IMAGE} AS ui-builder
WORKDIR /build/eterna-ingest-ui

ARG HTTP_PROXY
ARG HTTPS_PROXY
ARG http_proxy
ARG https_proxy
ARG NO_PROXY
ENV HTTP_PROXY=$HTTP_PROXY \
    HTTPS_PROXY=$HTTPS_PROXY \
    http_proxy=$http_proxy \
    https_proxy=$https_proxy \
    NO_PROXY=$NO_PROXY

COPY eterna-ingest-ui/package.json eterna-ingest-ui/package-lock.json ./
RUN --mount=type=cache,target=/root/.npm \
    --mount=type=secret,id=ca_bundle \
    if [ -s /run/secrets/ca_bundle ]; then export NODE_EXTRA_CA_CERTS=/run/secrets/ca_bundle; fi; \
    npm ci

COPY eterna-ingest-ui/ .
RUN mkdir -p ../eterna-ingest-service/src/main/resources/static && npm run build

# ─── Steg 2: Bygg Java-tjänsten ──────────────────────────────────────────────
FROM ${MAVEN_IMAGE} AS java-builder
WORKDIR /build

COPY eterna-ingest-service/settings.xml /root/.m2/settings.xml

# Kopiera Maven-filer
COPY pom.xml .
COPY eterna-sip-commons/ eterna-sip-commons/
COPY eterna-ingest-service/ eterna-ingest-service/
COPY --from=ui-builder /build/eterna-ingest-service/src/main/resources/static /build/eterna-ingest-service/src/main/resources/static

# Autentisering mot GitHub Packages — kräver secrets github_username och github_token
# Valfri secret maven_settings som ersätter default settings.xml
# Cacha Maven-beroende i en cache mount.
RUN --mount=type=cache,target=/root/.m2/repository \
    --mount=type=secret,id=github_username \
    --mount=type=secret,id=github_token \
    --mount=type=secret,id=maven_settings \
    set -eu; \
    test -s /run/secrets/github_username || { echo "ERROR: github_username secret saknas"; exit 1; }; \
    test -s /run/secrets/github_token    || { echo "ERROR: github_token secret saknas"; exit 1; }; \
    SETTINGS=""; \
    [ -s /run/secrets/maven_settings ] && SETTINGS="-s /run/secrets/maven_settings"; \
    GITHUB_USERNAME="$(cat /run/secrets/github_username)" \
    GITHUB_TOKEN="$(cat /run/secrets/github_token)" \
    mvn $SETTINGS -B -ntp package -Dmaven.test.skip=true

# ─── Steg 3: Runtime-image ───────────────────────────────────────────────────
FROM ${JRE_IMAGE}
WORKDIR /app

RUN addgroup -S eterna && adduser -S eterna -G eterna

COPY --from=java-builder /build/eterna-ingest-service/target/*.jar app.jar

RUN mkdir -p /config/overlay /tmp/eterna-ingest && \
    chown -R eterna:eterna /app /config /tmp/eterna-ingest

USER eterna

EXPOSE 8080

HEALTHCHECK --interval=30s --timeout=5s --start-period=30s \
  CMD wget -qO- http://localhost:8080/actuator/health || exit 1

ENTRYPOINT ["java", "-jar", "app.jar"]
