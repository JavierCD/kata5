FROM eclipse-temurin:21-jdk-alpine
WORKDIR /app
COPY src/main/java /app/src
RUN mkdir -p /app/out && javac -d /app/out $(find /app/src -name "*.java")
ENTRYPOINT ["java", "-cp", "/app/out", "software.ulpgc.katas.CatalogServer"]