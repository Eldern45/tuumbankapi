FROM gradle:9.4-jdk21 AS build
WORKDIR /workspace
COPY settings.gradle build.gradle ./
COPY gradle gradle
COPY src src
RUN gradle --no-daemon clean bootJar -x test

FROM eclipse-temurin:21-jre
WORKDIR /app
COPY --from=build /workspace/build/libs/*.jar /app/app.jar
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
