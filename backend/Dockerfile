# API Vértice Invest — imagem em duas etapas (build com JDK, execução só com JRE, usuário sem root)
FROM eclipse-temurin:21-jdk AS build
WORKDIR /app
COPY .mvn .mvn
COPY mvnw pom.xml spotbugs-security.xml spotbugs-exclude.xml ./
RUN chmod +x mvnw && ./mvnw -B -q dependency:go-offline
COPY src src
RUN ./mvnw -B -q -DskipTests package && cp target/carteira-acoes-api-*.jar app.jar

FROM eclipse-temurin:21-jre
LABEL org.opencontainers.image.title="vertice-invest-api" \
      org.opencontainers.image.authors="João Augusto"
RUN useradd --system --uid 10001 vertice
WORKDIR /app
COPY --from=build /app/app.jar app.jar
USER 10001
EXPOSE 8085
ENV JAVA_TOOL_OPTIONS="-XX:MaxRAMPercentage=75 -XX:+ExitOnOutOfMemoryError"
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
