# Etapa 1: compila el proyecto con Maven (no necesita el wrapper mvnw)
FROM maven:3.9-eclipse-temurin-25 AS build

WORKDIR /app
COPY pom.xml ./
RUN mvn -q -DskipTests dependency:go-offline

COPY src/ src/
RUN mvn -q -Dmaven.test.skip=true package

# Etapa 2: imagen liviana solo con el .jar
FROM eclipse-temurin:25-jre-alpine

WORKDIR /app

# Usuario sin privilegios: si alguien vulnera la app, no queda como root dentro del contenedor
RUN addgroup -S belmonte && adduser -S belmonte -G belmonte

COPY --from=build /app/target/*.jar app.jar

USER belmonte

EXPOSE 8087

ENTRYPOINT ["java", "-jar", "app.jar"]
