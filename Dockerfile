FROM eclipse-temurin:21-jdk AS build
WORKDIR /workspace
COPY backend/ ./backend/
COPY frontend/ ./frontend/
WORKDIR /workspace/backend
RUN chmod +x mvnw && ./mvnw -B -ntp package -DskipTests

FROM eclipse-temurin:21-jre
WORKDIR /app
COPY --from=build /workspace/backend/target/smart-parking-0.0.1-SNAPSHOT.jar app.jar
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "app.jar"]
