FROM maven:3.9-eclipse-temurin-17 AS build
WORKDIR /app
COPY pom.xml .
RUN mvn dependency:go-offline -B || true
COPY src ./src
RUN mvn clean package -DskipTests -B

FROM eclipse-temurin:17-jre-alpine
WORKDIR /app
RUN apk add --no-cache tzdata
ENV TZ=Asia/Ho_Chi_Minh
ENV JAVA_OPTS="-XX:+UseSerialGC -Xms32m -Xmx104m -XX:MaxMetaspaceSize=84m -XX:ReservedCodeCacheSize=28m -Xss256k -XX:MinHeapFreeRatio=10 -XX:MaxHeapFreeRatio=20 -XX:+ExitOnOutOfMemoryError"
COPY --from=build /app/target/payment-service-1.0.0.jar app.jar
EXPOSE 8083
HEALTHCHECK --interval=15s --timeout=5s --retries=10 --start-period=25s \
  CMD wget -qO- http://localhost:8083/api/payment/health >/dev/null 2>&1 || exit 1
ENTRYPOINT ["sh", "-c", "exec java $JAVA_OPTS -jar /app/app.jar"]
