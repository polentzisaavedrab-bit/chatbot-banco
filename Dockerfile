# Imagen única con backend + frontend. Construir desde la raíz del proyecto:
#   docker build -t chatbot-banco .
# Ejecutar: ver docker-compose.yml o docs/DESPLIEGUE.md (necesita PostgreSQL y los secretos).

# ---------- Etapa 1: compilar el frontend (React + Vite) ----------
FROM node:22-alpine AS frontend
WORKDIR /app/frontend
COPY frontend/package.json frontend/package-lock.json ./
RUN npm ci
COPY frontend/ ./
RUN npm run build

# ---------- Etapa 2: compilar el backend con el frontend dentro ----------
FROM maven:3.9-eclipse-temurin-21 AS backend
WORKDIR /app/backend
COPY backend/pom.xml ./
RUN mvn -q dependency:go-offline
COPY backend/src ./src
COPY --from=frontend /app/frontend/dist ./src/main/resources/static
RUN mvn -q -DskipTests package && cp target/chatbot-*.jar /app/app.jar

# ---------- Etapa 3: imagen final, solo con el JRE ----------
FROM eclipse-temurin:21-jre-alpine
# Usuario sin privilegios
RUN addgroup -S app && adduser -S app -G app
USER app
WORKDIR /app
COPY --from=backend /app/app.jar app.jar
ENV SPRING_PROFILES_ACTIVE=prod \
    PORT=8080 \
    JAVA_OPTS="-XX:MaxRAMPercentage=75 -Djava.awt.headless=true"
EXPOSE 8080
HEALTHCHECK --interval=30s --timeout=5s --start-period=60s \
    CMD wget -qO- "http://localhost:${PORT}/api/health" || exit 1
ENTRYPOINT ["sh", "-c", "exec java $JAVA_OPTS -jar app.jar"]
