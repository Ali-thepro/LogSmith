FROM eclipse-temurin:21-jre-alpine
WORKDIR /app
COPY build/libs/search-*.jar app.jar
EXPOSE 8086
ENTRYPOINT ["java", "-jar", "app.jar"]
