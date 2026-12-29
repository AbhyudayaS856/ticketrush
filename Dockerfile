# ---------- Stage 1: build the jar ----------
FROM eclipse-temurin:25-jdk AS build
WORKDIR /app

# Download dependencies first (cached unless pom.xml changes)
COPY .mvn .mvn
COPY mvnw pom.xml ./
RUN sed -i 's/\r$//' mvnw && chmod +x mvnw && ./mvnw -q dependency:go-offline

# Then copy the code and build (tests need a database, so they run separately)
COPY src src
RUN ./mvnw -q package -DskipTests

# ---------- Stage 2: a small image that only runs it ----------
FROM eclipse-temurin:25-jre
WORKDIR /app

# Don't run as root inside the container
RUN useradd --system appuser
COPY --from=build /app/target/*.jar app.jar
USER appuser

EXPOSE 8080
ENTRYPOINT ["java", "-jar", "app.jar"]