# ---- Build Stage (Java 17) ----
FROM maven:3.9-eclipse-temurin-17 AS build
WORKDIR /app
COPY pom.xml .
RUN mvn dependency:go-offline -B || true
COPY src ./src
RUN mvn clean package -DskipTests -B

# ---- Runtime Stage (Ultra-Lean Java 17 Media Microservice ~80 MiB RAM) ----
FROM eclipse-temurin:17-jre-alpine
WORKDIR /app
RUN apk add --no-cache tzdata && mkdir -p /app/uploads
ENV TZ=Asia/Ho_Chi_Minh
ENV JAVA_OPTS="-XX:+UseSerialGC -Xms24m -Xmx72m -XX:MaxMetaspaceSize=72m -XX:ReservedCodeCacheSize=24m -Xss256k -XX:MinHeapFreeRatio=10 -XX:MaxHeapFreeRatio=20 -XX:+ExitOnOutOfMemoryError"
COPY --from=build /app/target/media-service-1.0.0.jar app.jar
EXPOSE 8084
HEALTHCHECK --interval=15s --timeout=5s --retries=8 --start-period=20s \
  CMD wget -qO- http://localhost:8084/api/files/health >/dev/null 2>&1 || exit 1
ENTRYPOINT ["sh", "-c", "exec java $JAVA_OPTS -jar /app/app.jar"]
