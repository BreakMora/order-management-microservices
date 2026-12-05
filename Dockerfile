# Solo copia el jar ya compilado (mvnw.cmd -DskipTests package). JRE, no JDK.
FROM eclipse-temurin:25-jre-alpine
ARG SERVICE
WORKDIR /app
RUN addgroup -S app && adduser -S app -G app
COPY ${SERVICE}/target/${SERVICE}.jar app.jar
USER app
# Tope de heap y demás opciones: JAVA_TOOL_OPTIONS en docker-compose.yml
ENTRYPOINT ["java", "-jar", "app.jar"]
