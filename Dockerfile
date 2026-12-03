# Multi-stage build for Render Free / container deployment
# Stage 1: Build and test the WAR package
FROM maven:3.9-eclipse-temurin-17 AS builder
WORKDIR /app

COPY pom.xml .
RUN mvn dependency:go-offline -B

COPY src ./src
RUN mvn clean package -B

# Stage 2: Run with Apache Tomcat 10.1 as a non-root user
FROM tomcat:10.1-jdk17-temurin

# Remove default Tomcat webapps and create dedicated non-root runtime user
RUN rm -rf /usr/local/tomcat/webapps/* \
    && groupadd --system pulsefit \
    && useradd --system --gid pulsefit --home-dir /usr/local/tomcat --shell /usr/sbin/nologin pulsefit \
    && chown -R pulsefit:pulsefit /usr/local/tomcat

# Copy only the compiled WAR artifact into Tomcat's webapps directory
COPY --from=builder --chown=pulsefit:pulsefit /app/target/ROOT.war /usr/local/tomcat/webapps/ROOT.war

ENV APP_ENV=production \
    DB_ALLOW_H2_FALLBACK=false \
    COOKIE_SECURE=true \
    CATALINA_OPTS="-XX:+UseContainerSupport -XX:MaxRAMPercentage=75.0 -Djava.security.egd=file:/dev/./urandom"

USER pulsefit

# Document default Tomcat HTTP port (overridden at runtime via $PORT)
EXPOSE 8080

# Bind Render's dynamic $PORT and exec Tomcat directly for graceful SIGTERM shutdown
CMD ["sh", "-c", "sed -i \"s/port=\\\"8080\\\"/port=\\\"${PORT:-8080}\\\"/g\" /usr/local/tomcat/conf/server.xml && exec catalina.sh run"]
