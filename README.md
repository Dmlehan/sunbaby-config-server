# Sun Baby Config Server (`sunbaby-config-server`)

Centralized **Spring Cloud Config Server** for the **Sun Baby English Student Management System** (ITS 2130 – Enterprise Cloud Architecture).

## Role in Architecture
- **Parent Repository:** `sunbaby-backend-platform` (Git submodule)
- **Port:** `8888`
- **Stack:** Java 25, Spring Boot `4.0.10`, Spring Cloud `2025.1.5` (`spring-cloud-config-server`, `spring-boot-starter-actuator`)
- **Configuration Storage:** Git-backed configuration repository located under [`config-repo/`](./config-repo) on the `main` branch (`https://github.com/Dmlehan/sunbaby-config-server.git`, `search-paths: config-repo`).

## Centralized Configuration Files (`config-repo/`)
- `application.yml` — Shared virtual threads, graceful shutdown, Actuator probes, and Eureka lease defaults
- `sunbaby-eureka-server.yml` — Eureka registry settings (standalone default & multi-zone `prod` peer profile)
- `sunbaby-api-gateway.yml` — Gateway routes (`student`, `payment`, `exam`), CORS, and security path defaults
- `sunbaby-student-service.yml` — Phase 2 Student Service (MySQL + GCS) template
- `sunbaby-payment-service.yml` — Phase 3 Payment Service (MongoDB + GCS receipt limits) template
- `sunbaby-exam-service.yml` — Phase 4 Exam Service (MongoDB) template

## Build, Test & Run (Java 25, Non-Containerized)

```powershell
$env:JAVA_HOME = "C:\Users\USER\.jdks\jdk-25.0.5.1+2"
$env:Path = "$env:JAVA_HOME\bin;$env:Path"

# Build & run automated tests
mvn clean test package

# Run Config Server (Git-backed)
java -jar target/sunbaby-config-server-0.1.0-SNAPSHOT.jar

# Optional local-native profile (reads ./config-repo directly without remote Git pull)
java -jar target/sunbaby-config-server-0.1.0-SNAPSHOT.jar --spring.profiles.active=local-native
```

## Health & Verification Endpoints
- `GET http://localhost:8888/actuator/health`
- `GET http://localhost:8888/actuator/health/readiness`
- `GET http://localhost:8888/sunbaby-eureka-server/default`
- `GET http://localhost:8888/sunbaby-api-gateway/default`
