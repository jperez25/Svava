# Built from the repo root after: ./mvnw -pl services/pricing -am package -DskipTests
FROM amazoncorretto:25
WORKDIR /app
COPY services/pricing/target/pricing.jar app.jar
USER nobody
EXPOSE 8081
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
