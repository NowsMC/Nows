FROM eclipse-temurin:25-jdk

RUN apt-get update \
    && apt-get install -y --no-install-recommends \
        bash \
        ca-certificates \
        curl \
        dirmngr \
        gnupg \
        procps \
        unzip \
        zip \
    && rm -rf /var/lib/apt/lists/*

WORKDIR /workspace

ENV GRADLE_USER_HOME=/workspace/.gradle-docker
ENV CI=true

COPY gradlew gradlew.bat settings.gradle.kts build.gradle.kts gradle.properties ./
COPY gradle ./gradle
COPY docker/nows-entrypoint.sh /usr/local/bin/nows-entrypoint

RUN chmod +x ./gradlew /usr/local/bin/nows-entrypoint

COPY . .

ENTRYPOINT ["nows-entrypoint"]
CMD ["./gradlew", "--no-parallel", "--max-workers=1", "dist"]
