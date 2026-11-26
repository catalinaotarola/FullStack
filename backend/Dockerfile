# Dockerfile: construye UN microservicio y lo empaqueta en una imagen. Se usa con --build-arg MODULE=<seguridad|usuarios|productos|ventas|gateway>.
# Etapa 1 (build): Maven compila SOLO ese módulo (y "common", del que depende). Etapa 2 (ejecución): imagen liviana con Java, usuario sin privilegios y curl (para el healthcheck).
FROM maven:3.9.11-eclipse-temurin-21 AS build
ARG MODULE
WORKDIR /src
COPY . .
RUN mvn -B -q -DskipTests -pl ${MODULE} -am package

FROM eclipse-temurin:21-jre-noble
ARG MODULE
WORKDIR /app
RUN sed -i 's|http://|https://|g' /etc/apt/sources.list.d/ubuntu.sources \
  && apt-get update \
  && apt-get install -y --no-install-recommends curl \
  && rm -rf /var/lib/apt/lists/* \
  && install -d -o 10001 -g 10001 -m 0750 /app/data
COPY --from=build /src/${MODULE}/target/${MODULE}-1.0.0.jar /app/app.jar
USER 10001:10001
ENTRYPOINT ["java","-jar","/app/app.jar"]
