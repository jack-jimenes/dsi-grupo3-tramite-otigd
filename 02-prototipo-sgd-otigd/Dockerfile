FROM eclipse-temurin:17-jre-alpine
ENV TZ=America/Lima
WORKDIR /app
COPY target/sgd-otigd-api.jar app.jar
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
