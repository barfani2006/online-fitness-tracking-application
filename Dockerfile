# Multi-stage build for Railway deployment
# Stage 1: Build the WAR package
FROM maven:3.9-eclipse-temurin-17 AS builder
WORKDIR /app
COPY pom.xml .
RUN mvn dependency:go-offline -B
COPY src ./src
RUN mvn clean package -DskipTests

# Stage 2: Run with Apache Tomcat 10.1
FROM tomcat:10.1-jdk17-temurin

# Clean out default Tomcat web applications
RUN rm -rf /usr/local/tomcat/webapps/*

# Copy the built ROOT.war into Tomcat's webapps directory
COPY --from=builder /app/target/ROOT.war /usr/local/tomcat/webapps/ROOT.war

# Support Railway dynamic $PORT
EXPOSE 8080

# Configure port binding dynamically from Railway's $PORT env variable and start Tomcat
CMD ["sh", "-c", "sed -i \"s/port=\\\"8080\\\"/port=\\\"${PORT:-8080}\\\"/g\" /usr/local/tomcat/conf/server.xml && catalina.sh run"]
