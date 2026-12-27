FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /app
COPY pom.xml .
COPY src src
RUN --mount=type=cache,target=/root/.m2,sharing=locked --mount=type=secret,id=build_ca \
    if [ -f /run/secrets/build_ca ]; then \
      keytool -importcert -cacerts -storepass changeit -noprompt -alias build-ca -file /run/secrets/build_ca || exit 1; \
    fi && mvn -B -ntp -DskipTests package

FROM eclipse-temurin:21-jre-alpine
WORKDIR /app
RUN addgroup -S atlas && adduser -S -G atlas atlas && mkdir /data && chown atlas:atlas /data
COPY --from=build /app/target/app.jar app.jar
USER atlas
EXPOSE 8083
ENTRYPOINT ["java","-Xmx256m","-jar","app.jar"]
