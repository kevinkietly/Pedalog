# Stage 1: build the jar with the full JDK. Tests run before merging, not in the image build.
FROM eclipse-temurin:25-jdk AS build
WORKDIR /build

# Dependencies change less often than code, so they get their own cached layer.
COPY .mvn/ .mvn/
COPY mvnw pom.xml ./
RUN ./mvnw -B -q dependency:go-offline

COPY src/ src/
RUN ./mvnw -B -q package -DskipTests

# Split the jar into layers, so a code change does not re-ship every library.
RUN java -Djarmode=tools -jar target/pedalog-api-*.jar extract --layers --application-filename pedalog-api.jar --destination extracted

# Stage 2: run it on the smaller JRE image, as a user without root rights.
FROM eclipse-temurin:25-jre-alpine
WORKDIR /app
RUN addgroup -S pedalog && adduser -S pedalog -G pedalog

COPY --from=build /build/extracted/dependencies/ ./
COPY --from=build /build/extracted/spring-boot-loader/ ./
COPY --from=build /build/extracted/snapshot-dependencies/ ./
COPY --from=build /build/extracted/application/ ./

USER pedalog
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "pedalog-api.jar"]
