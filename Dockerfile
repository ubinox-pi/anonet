FROM eclipse-temurin:25-jdk AS build
WORKDIR /build
COPY src/main/java/com/ src/main/java/com/
COPY scripts/build-relay.sh scripts/
COPY LICENSE .
RUN sh scripts/build-relay.sh

FROM eclipse-temurin:25-jre
WORKDIR /app
COPY --from=build /build/target/anonet-relay.jar .
USER 10001:10001
EXPOSE 51822/tcp
ENTRYPOINT ["java", "-XX:MaxRAMPercentage=65", "-jar", "/app/anonet-relay.jar"]
CMD ["51822"]
