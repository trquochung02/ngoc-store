# ---- Build Stage (Java 17) ----
FROM maven:3.9-eclipse-temurin-17 AS build
WORKDIR /app
COPY pom.xml .
RUN mvn dependency:go-offline -B || true
COPY src ./src
RUN mvn clean package -DskipTests -B

# ---- Runtime Stage (Java 17 JRE Alpine — Tuned Low-RAM JVM) ----
FROM eclipse-temurin:17-jre-alpine
WORKDIR /app
RUN apk add --no-cache tzdata && mkdir -p /app/uploads
ENV TZ=Asia/Ho_Chi_Minh
ENV JAVA_OPTS="-XX:+UseSerialGC -Xms32m -Xmx144m -XX:MaxMetaspaceSize=104m -XX:ReservedCodeCacheSize=32m -Xss256k -XX:MinHeapFreeRatio=10 -XX:MaxHeapFreeRatio=20 -XX:+ExitOnOutOfMemoryError"
COPY --from=build /app/target/ngoc-store-backend-1.0.0.jar app.jar
EXPOSE 8080
HEALTHCHECK --interval=15s --timeout=5s --retries=10 --start-period=30s \
  CMD wget -qO- http://localhost:8080/api/categories >/dev/null 2>&1 || exit 1
ENTRYPOINT ["sh", "-c", "exec java $JAVA_OPTS -jar /app/app.jar"]
