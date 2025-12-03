FROM eclipse-temurin:17-jdk-jammy AS build

# Устанавливаем Maven
RUN apt-get update && \
    apt-get install -y maven && \
    apt-get clean && \
    rm -rf /var/lib/apt/lists/*

WORKDIR /app

# Копируем pom.xml и скачиваем зависимости (для кэширования слоёв Docker)
COPY pom.xml .
RUN mvn dependency:go-offline -B

# Копируем исходный код и собираем проект
COPY src ./src
RUN mvn clean package -DskipTests -B && \
    ls -la /app/target/*.jar

FROM eclipse-temurin:17-jre-jammy

WORKDIR /app

# Копируем собранный JAR файл
COPY --from=build /app/target/suf-bot-backend-0.0.1-SNAPSHOT.jar app.jar

# JAVA_OPTS можно переопределить в docker-compose для включения удалённого дебага
ENV JAVA_OPTS=""

EXPOSE 8080 5005

ENTRYPOINT ["sh", "-c", "java $JAVA_OPTS -jar app.jar"]


