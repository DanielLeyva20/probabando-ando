# ============================================================
# DOCKERFILE del backend (2 etapas: compilar y ejecutar).
# La imagen final solo lleva Java + el .jar, no Maven ni el código fuente.
#
# Construir (desde la carpeta del proyecto, donde está este archivo):
#   docker build -t valexpress-be:1.0 .
# Probar suelto (la base debe estar corriendo en el puerto 1450 de tu PC):
#   docker run -d -p 8080:8080 -e DB_URL="jdbc:sqlserver://host.docker.internal:1450;databaseName=ValExpress;encrypt=true;trustServerCertificate=true" valexpress-be:1.0
#
# Variables que entiende (ver application.properties): DB_URL, DB_USER, DB_PASSWORD, PORT, CORS_ORIGINS.
# CAMBIAR AL CASO: la versión de Java (debe coincidir con java.version del pom.xml).
# ============================================================

# ---- Etapa 1: compilar con Maven ----
FROM eclipse-temurin:25-jdk AS builder
WORKDIR /app

# Primero solo el pom: así Docker guarda en caché las dependencias
COPY .mvn/ .mvn
COPY mvnw pom.xml ./
RUN chmod +x mvnw && ./mvnw dependency:go-offline -B

COPY src ./src
RUN ./mvnw clean package -DskipTests -B

# ---- Etapa 2: ejecutar solo con Java ----
FROM eclipse-temurin:25-jre
WORKDIR /app

COPY --from=builder /app/target/*.jar app.jar

EXPOSE 8080
ENTRYPOINT ["java", "-jar", "app.jar"]
