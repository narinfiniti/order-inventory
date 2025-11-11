FROM eclipse-temurin:17-jdk-jammy as builder
WORKDIR /app
# Install Maven
RUN apt-get update && apt-get install -y maven && rm -rf /var/lib/apt/lists/*
COPY . .
RUN mvn clean package -DskipTests

FROM eclipse-temurin:17-jre-jammy
WORKDIR /app
COPY --from=builder /app/order-service/target/order-service-*.jar app.jar
EXPOSE 8081
ARG OTEL_AGENT_VERSION=1.29.0
# download OpenTelemetry javaagent at build time
RUN --mount=type=cache,target=/var/cache/apt curl -sSL -o /opt/opentelemetry-javaagent.jar \
	https://github.com/open-telemetry/opentelemetry-java-instrumentation/releases/download/v${OTEL_AGENT_VERSION}/opentelemetry-javaagent.jar || true
ENTRYPOINT ["java", "-javaagent:/opt/opentelemetry-javaagent.jar", "-jar", "app.jar"]