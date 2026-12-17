# Ban that chay mot cong: giao dien React (Vite build) nam trong jar Spring Boot.
# Quy trinh phat hanh: "mvnw test" va "npm test" xanh TRUOC khi docker build; trong image khong chay test (khong co DB).
# Build tren laptop hoac PC, khong build tren may ao (tranh tranh RAM voi ban dang chay).
# Phien ban: Node trung may dev (node -v), Java 21 trung pom.xml (maven-enforcer-plugin chan JDK khac 21).
# Nang Node o may dev thi sua dong FROM node ben duoi cung luc.

# --- Tang 1: build giao dien ---
FROM node:24.11.0-bookworm-slim AS web
WORKDIR /web
# Chep file khai bao phu thuoc truoc: code doi ma phu thuoc khong doi thi Docker dung lai lop npm ci da cache.
COPY frontend/package.json frontend/package-lock.json ./
RUN npm ci
COPY frontend/ ./
RUN npm run build

# --- Tang 2: build jar co giao dien ben trong ---
FROM eclipse-temurin:21-jdk AS api
WORKDIR /app
COPY backend/.mvn/ .mvn/
COPY backend/mvnw backend/pom.xml ./
RUN chmod +x mvnw && ./mvnw -B -q dependency:go-offline
COPY backend/src/ src/
COPY --from=web /web/dist/ src/main/resources/static/
# maven.test.skip: khong bien dich ca test (test da chay o may dev truoc khi build).
RUN ./mvnw -B -q -Dmaven.test.skip=true package \
    && cp target/backend-*.jar app.jar

# --- Tang 3: chi JRE va jar, chay bang user thuong ---
FROM eclipse-temurin:21-jre
RUN groupadd --system pis && useradd --system --gid pis --no-create-home pis
WORKDIR /app
COPY --from=api /app/app.jar app.jar
USER pis
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
