FROM eclipse-temurin:21-jdk AS build
WORKDIR /app
COPY .mvn .mvn
COPY mvnw pom.xml ./
RUN ./mvnw -q -B dependency:go-offline
COPY src src
RUN ./mvnw -q -B -DskipTests package

FROM eclipse-temurin:21-jre
WORKDIR /app
COPY --from=build /app/target/*.jar app.jar
# Démo : base H2 en mémoire + 3 salles. Pour PostgreSQL : SPRING_PROFILES_ACTIVE=prod + DB_URL, DB_USER, DB_PASSWORD.
ENV JAVA_TOOL_OPTIONS="-Xmx320m"
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "app.jar"]
