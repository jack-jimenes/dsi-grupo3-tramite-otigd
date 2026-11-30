# Etapa 1: compilación con Maven y JDK 17 (no requiere compilar antes en la máquina anfitriona).
FROM maven:3.9.9-eclipse-temurin-17 AS compilacion
WORKDIR /fuente
COPY pom.xml .
RUN mvn -B -q dependency:go-offline
COPY src ./src
# Las pruebas se ejecutan en CI (mvn verify); la imagen solo empaqueta.
RUN mvn -B -q package -DskipTests

# Etapa 2: ejecución con JRE 17, usuario sin privilegios y verificación de salud.
FROM eclipse-temurin:17-jre-alpine
ENV TZ=America/Lima
RUN addgroup -S sgd && adduser -S -G sgd -H -s /sbin/nologin sgd
WORKDIR /app
COPY --from=compilacion --chown=sgd:sgd /fuente/target/sgd-otigd-api.jar app.jar
USER sgd
EXPOSE 8080
HEALTHCHECK --interval=15s --timeout=3s --start-period=60s --retries=3 \
    CMD wget -qO- http://127.0.0.1:8080/actuator/health | grep -q '"status":"UP"' || exit 1
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
