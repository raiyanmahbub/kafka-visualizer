FROM gradle:8.7-jdk21 AS build
WORKDIR /app
COPY . .
RUN gradle installDist --no-daemon

FROM eclipse-temurin:21-jre
WORKDIR /app
COPY --from=build /app/build/install/kafka-visualizer-backend /app
EXPOSE 8080
CMD ["/app/bin/kafka-visualizer-backend"]

