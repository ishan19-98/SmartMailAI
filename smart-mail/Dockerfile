# ---- Build stage ----
FROM eclipse-temurin:17-jdk AS build
WORKDIR /build

# Dependencies are downloaded in their own layer, so a code change does not fetch them again
COPY .mvn/ .mvn/
COPY mvnw pom.xml ./
RUN chmod +x mvnw && ./mvnw -B dependency:go-offline

COPY src/ src/
# Tests are not run here; run ./mvnw test before building the image
RUN ./mvnw -B clean package -DskipTests

# ---- Run stage ----
FROM eclipse-temurin:17-jre
WORKDIR /app

# Run as a non-root user that can write the H2 database to /app/data
RUN useradd --system --no-create-home smartmail \
    && mkdir data \
    && chown smartmail:smartmail data

COPY --from=build /build/target/*.jar app.jar

USER smartmail
VOLUME /app/data
EXPOSE 8080

# Keep the exec form: a shell can drop variables with dots in their names, such as the Gemini API key
ENTRYPOINT ["java", "-jar", "app.jar"]
