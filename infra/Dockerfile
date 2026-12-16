FROM eclipse-temurin:25-jre
ARG MODULE
COPY ${MODULE}/build/libs/*.jar /app.jar
USER 10001
ENTRYPOINT ["java", "-XX:MaxRAMPercentage=70", "-jar", "/app.jar"]
