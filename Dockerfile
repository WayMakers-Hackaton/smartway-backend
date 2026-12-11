# syntax=docker/dockerfile:1

FROM maven:3.9-eclipse-temurin-21@sha256:99e61abcff91a9b1333463bd8451fb18495d6eba9250ac66a338b518f8278320 AS build
WORKDIR /build

COPY pom.xml ./
COPY src ./src
RUN --mount=type=cache,id=smartway-maven,target=/root/.m2,sharing=locked \
    mvn --batch-mode --no-transfer-progress verify

FROM eclipse-temurin:21-jre-noble@sha256:d8c4be3c3bfbb003cf84ce7ad32dd73533cee8f21bd8a0a1f9a38eaddcdfd443 AS runtime
WORKDIR /app

RUN apt-get update \
    && apt-get upgrade -y --no-install-recommends \
    && apt-get install -y --no-install-recommends curl ca-certificates \
    && rm -rf /var/lib/apt/lists/* \
    && groupadd --gid 10001 smartway \
    && useradd --uid 10001 --gid smartway --no-create-home --home-dir /app --shell /usr/sbin/nologin smartway \
    && mkdir -p /app/tmp \
    && chown 10001:10001 /app/tmp \
    && chmod 0700 /app/tmp \
    && curl --fail --silent --show-error --location --retry 3 --proto '=https' \
        https://truststore.pki.rds.amazonaws.com/global/global-bundle.pem \
        --output /app/rds-ca.pem \
    && chmod 0444 /app/rds-ca.pem

COPY --from=build --chmod=0444 /build/target/*.jar /app/app.jar

ENV JAVA_TOOL_OPTIONS="-XX:MaxRAMPercentage=70.0 -XX:+ExitOnOutOfMemoryError -Djava.io.tmpdir=/app/tmp"

# Preserve the non-root directory ownership in the Fargate ephemeral bind volume.
VOLUME ["/app/tmp"]

USER 10001:10001
EXPOSE 8080

# Readiness includes application state and database connectivity.
HEALTHCHECK --interval=30s --timeout=5s --start-period=120s --retries=3 \
    CMD curl --fail --silent --show-error --max-time 4 http://localhost:8080/actuator/health/readiness || exit 1

ENTRYPOINT ["java", "-jar", "/app/app.jar"]
