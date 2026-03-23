FROM eclipse-temurin:25-jdk AS build

WORKDIR /app
COPY pom.xml .
COPY src ./src
COPY .mvn ./.mvn
COPY mvnw .
RUN chmod +x mvnw && ./mvnw clean package -DskipTests -q

FROM eclipse-temurin:25-jre

WORKDIR /app
COPY --from=build /app/target/anonet-client-1.0-SNAPSHOT.jar anonet-node.jar

EXPOSE 51821 51822 51823

ENTRYPOINT ["java", "--add-opens", "java.base/sun.misc=ALL-UNNAMED", "-cp", "anonet-node.jar", "com.anonet.anonetclient.relay.RelayServerMain"]
CMD ["51822"]
