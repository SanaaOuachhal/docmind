FROM maven:3.9-eclipse-temurin-17 AS build
WORKDIR /src
COPY pom.xml .
COPY src ./src
RUN mvn -B -ntp package -DskipTests

FROM eclipse-temurin:17-jre-jammy
RUN apt-get update \
    && apt-get install -y --no-install-recommends curl libgomp1 \
    && rm -rf /var/lib/apt/lists/* \
    && useradd --system --uid 10001 --home /var/cache/docmind docmind \
    && mkdir -p /var/cache/docmind/models \
    && chown -R docmind:docmind /var/cache/docmind
WORKDIR /app
COPY --from=build /src/target/docmind.jar /app/docmind.jar
COPY docker-entrypoint.sh /docker-entrypoint.sh
RUN chmod +x /docker-entrypoint.sh
USER docmind
ENV HOME=/var/cache/docmind \
    DOCMIND_MODEL_CACHE=/var/cache/docmind/models \
    DOCMIND_AI_MODE=fallback
EXPOSE 8080
ENTRYPOINT ["/docker-entrypoint.sh"]
