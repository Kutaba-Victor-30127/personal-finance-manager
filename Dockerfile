# =========================
# Stage 1 - Build
# =========================
FROM eclipse-temurin:21-jdk AS builder

WORKDIR /app

COPY . .

RUN chmod +x mvnw
RUN ./mvnw clean package -DskipTests

# =========================
# Stage 2 - Runtime
# =========================
FROM eclipse-temurin:21-jre

WORKDIR /app

COPY --from=builder /app/target/finance-manager-0.0.1-SNAPSHOT.jar app.jar

# The image is meant for deployment, so it runs with the prod profile by default.
# docker-compose.yml overrides this with dev for local runs.
ENV SPRING_PROFILES_ACTIVE=prod

# The JVM gives the heap only 25% of the container memory by default.
# On a 512 MB free instance that is 128 MB, too little for Spring Boot + Hibernate.
ENV JAVA_TOOL_OPTIONS="-XX:MaxRAMPercentage=75"

EXPOSE 8080

ENTRYPOINT ["java","-jar","app.jar"]