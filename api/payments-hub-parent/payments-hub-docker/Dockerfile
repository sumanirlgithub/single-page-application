
FROM eclipse-temurin:21-jdk

WORKDIR /app

COPY payments-hub-api/target/payments-hub-api-1.0-SNAPSHOT.jar payments-hub-api-1.0-SNAPSHOT.jar

COPY payments-hub-api/certs/ ./certs/

EXPOSE 8443

ENTRYPOINT ["java", "-jar", "payments-hub-api-1.0-SNAPSHOT.jar"]
