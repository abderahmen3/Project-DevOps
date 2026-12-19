# URL Shortener API --- DevOps Project

A REST API that converts long URLs into short links. This project
demonstrates an end-to-end DevOps workflow using Spring Boot,
PostgreSQL, Docker, GitHub Actions, Kubernetes, and an observability
stack.

**Repository:**
[Project-DevOps](https://github.com/abderahmen3/Project-DevOps)

## Table of Contents

-   [Features](#features)
-   [Technology Stack](#technology-stack)
-   [Prerequisites](#prerequisites)
-   [Run Locally](#run-locally)
-   [Run with Docker Compose](#run-with-docker-compose)
-   [API Reference](#api-reference)
-   [Observability](#observability)
-   [CI/CD and Security](#cicd-and-security)
-   [Kubernetes Deployment](#kubernetes-deployment)
-   [Project Structure](#project-structure)
-   [Useful Commands](#useful-commands)

## Features

-   Create a short code for an HTTP or HTTPS URL.
-   Retrieve the original URL using its short code.
-   Redirect a short URL to its original destination.
-   Delete a shortened URL.
-   Validate incoming requests and return appropriate HTTP errors.
-   Persist URL records in PostgreSQL.
-   Expose application health and Prometheus metrics through Spring Boot
    Actuator.

## Technology Stack

| Area | Technologies |
|---|---|
| Backend | Java 17, Spring Boot |
| Build | Maven |
| Database | PostgreSQL 17 |
| Containerization | Docker, Docker Compose |
| CI/CD | GitHub Actions |
| Image registry | Docker Hub |
| Orchestration | Kubernetes, Minikube |
| Metrics and dashboards | Prometheus, Grafana |
| Distributed tracing | Micrometer Tracing, Zipkin |
| Structured logging | Logback JSON Encoder |
| Static analysis | Semgrep |
| Dynamic analysis | OWASP ZAP |

## Prerequisites

For local execution:

-   Java 17
-   Git
-   PostgreSQL 17 (if running the API outside Docker)
-   PowerShell on Windows, or a compatible terminal

For containerized execution:

-   Docker Desktop with the Docker Engine running
-   Docker Compose v2

For Kubernetes deployment:

-   Minikube
-   kubectl
-   Docker

## Run Locally

### 1. Clone the repository

``` bash
git clone https://github.com/abderahmen3/Project-DevOps.git
cd Project-DevOps
```

### 2. Configure PostgreSQL

Create a PostgreSQL database named `urlshortener` and make sure
PostgreSQL is listening on port `5432`.

The application uses these environment variables:

  Variable        Description         Local example
  --------------- ------------------- ---------------------
  `DB_HOST`       PostgreSQL host     `localhost`
  `DB_PORT`       PostgreSQL port     `5432`
  `DB_NAME`       Database name       `urlshortener`
  `DB_USERNAME`   Database username   `postgres`
  `DB_PASSWORD`   Database password   Your local password

Do not commit real credentials to Git.

### 3. Set environment variables

**PowerShell:**

``` powershell
$env:DB_HOST = "localhost"
$env:DB_PORT = "5432"
$env:DB_NAME = "urlshortener"
$env:DB_USERNAME = "postgres"
$env:DB_PASSWORD = "your-local-password"
```

Replace `your-local-password` with the password configured for your
local PostgreSQL user.

### 4. Start the application

On Windows:

``` powershell
.\mvnw.cmd spring-boot:run
```

On Linux or macOS:

``` bash
chmod +x mvnw
./mvnw spring-boot:run
```

The API should be available at:

``` text
http://localhost:8080
```

Check application health:

``` text
http://localhost:8080/actuator/health
```

Expected response:

``` json
{
  "status": "UP"
}
```

## Run with Docker Compose

Docker Compose starts the API, PostgreSQL, Prometheus, Grafana, and
Zipkin services defined in `docker-compose.yml`.

### 1. Configure environment variables

Create your local `.env` file from the example:

**PowerShell:**

``` powershell
Copy-Item .env.example .env
```

Edit `.env` and set values for the database:

``` env
DB_NAME=urlshortener
DB_USERNAME=postgres
DB_PASSWORD=replace-with-a-local-password
DB_PORT=5432
```

Use a strong local password. The `.env` file is ignored by Git and
should not be committed.

### 2. Build and start the services

``` bash
docker compose up --build -d
```

Check service status:

``` bash
docker compose ps
```

View logs:

``` bash
docker compose logs -f api
```

### 3. Access the services

  Service              URL
  -------------------- ---------------------------------------
  URL Shortener API    http://localhost:8080
  Health endpoint      http://localhost:8080/actuator/health
  Prometheus           http://localhost:9090
  Prometheus targets   http://localhost:9090/targets
  Grafana              http://localhost:3000
  Zipkin               http://localhost:9411

Use the Grafana administrator credentials configured during your initial
Grafana setup. Change any default password before using the service
beyond local development.

### 4. Stop the services

``` bash
docker compose down
```

To also delete the named database and Grafana volumes, run:

``` bash
docker compose down -v
```

**Warning:** `docker compose down -v` permanently removes data stored in
those Docker volumes.

## API Reference

Base URL:

``` text
http://localhost:8080
```

### Create a short URL

**Request**

``` http
POST /api/urls
Content-Type: application/json
```

``` json
{
  "originalUrl": "https://www.example.com/articles/devops"
}
```

**Example using curl**

``` bash
curl -X POST http://localhost:8080/api/urls \
  -H "Content-Type: application/json" \
  -d '{"originalUrl":"https://www.example.com/articles/devops"}'
```

**Example response**

The generated short code and short URL are returned by the API. For
example:

``` json
{
  "originalUrl": "https://www.example.com/articles/devops",
  "shortCode": "aB12cD",
  "shortUrl": "http://localhost:8080/aB12cD"
}
```

The short code in this example is illustrative; the API generates its
own code.

### Retrieve URL information

**Request**

``` http
GET /api/urls/{code}
```

**Example**

``` bash
curl http://localhost:8080/api/urls/aB12cD
```

Returns the stored URL information for the specified short code.

### Redirect to the original URL

**Request**

``` http
GET /{code}
```

**Example**

``` bash
curl -i http://localhost:8080/aB12cD
```

The endpoint responds with an HTTP redirect to the original URL. A
browser follows the redirect automatically.

### Delete a short URL

**Request**

``` http
DELETE /api/urls/{code}
```

**Example**

``` bash
curl -i -X DELETE http://localhost:8080/api/urls/aB12cD
```

The response indicates whether the URL was deleted successfully.

### Health check

``` bash
curl http://localhost:8080/actuator/health
```

### Error handling

The API validates input and returns appropriate HTTP error responses.
For example, an invalid URL request can return `400 Bad Request`, while
a short code that does not exist can return `404 Not Found`.

## Observability

The application exposes Prometheus metrics through Spring Boot Actuator:

``` text
http://localhost:8080/actuator/prometheus
```

Prometheus is configured to scrape the API service. Grafana does not
provision its Prometheus datasource automatically. After opening
Grafana, add a Prometheus datasource manually with this URL:

``` text
http://prometheus:9090
```

Use `prometheus` because the Grafana and Prometheus containers share
the Docker Compose network. The URL `http://localhost:9090` is only
reachable from the host, not from the Grafana container.

After adding the datasource, Grafana can display application and JVM
metrics, including request activity, response times, heap memory, and
CPU usage.

Structured application logs are emitted in JSON format. Zipkin provides
a UI for inspecting distributed traces.

To generate sample API traffic for dashboard testing, use the PowerShell
`traffic-generator.ps1` script if it is present in the project root:

``` powershell
.\traffic-generator.ps1
```

## CI/CD and Security

The GitHub Actions workflow is located at:

``` text
.github/workflows/ci-cd.yml
```

The workflow is configured to run on pushes and pull requests targeting
`main`. It includes:

-   Maven build and automated tests.
-   Docker Compose configuration validation.
-   Docker image build.
-   Semgrep source-code analysis (SAST).
-   OWASP ZAP baseline dynamic scan (DAST).
-   Docker Hub image publication on pushes to `main`.

The Docker publishing job uses GitHub repository secrets named
`DOCKERHUB_USERNAME` and `DOCKERHUB_TOKEN`. Configure these in the
repository's **Settings → Secrets and variables → Actions**. Never put
registry credentials directly in the workflow file.

The workflow uploads the ZAP HTML report as an Actions artifact when the
report is generated.

## Kubernetes Deployment

The Kubernetes manifests are stored in the `k8s/` directory:

-   `namespace.yaml`
-   `postgres.yaml`
-   `api.yaml`

The deployment uses a dedicated namespace, a PostgreSQL
PersistentVolumeClaim, a Kubernetes Secret for database credentials, and
liveness/readiness probes for the API.

### 1. Start Minikube

``` bash
minikube start --driver=docker
```

### 2. Build the API image inside Minikube

Run this from the repository root:

``` bash
minikube image build -t url-shortener:1.0 .
```

The API manifest uses this local image with `imagePullPolicy: Never`.

### 3. Create the namespace

``` bash
kubectl apply -f k8s/namespace.yaml
```

### 4. Create the PostgreSQL Secret

Create the Secret interactively in PowerShell so the password is not
written into the manifest:

``` powershell
$dbPassword = Read-Host "Enter a PostgreSQL password" -AsSecureString
$plainPassword = [Net.NetworkCredential]::new("", $dbPassword).Password

kubectl create secret generic postgres-secret `
  --namespace=url-shortener `
  --from-literal=POSTGRES_USER=postgres `
  --from-literal=POSTGRES_PASSWORD="$plainPassword" `
  --from-literal=POSTGRES_DB=urlshortener

Remove-Variable plainPassword, dbPassword
```

If the Secret already exists, do not run the create command again
unchanged. Update or recreate it deliberately if its credentials need to
change.

### 5. Apply the database and API manifests

``` bash
kubectl apply -f k8s/postgres.yaml
kubectl apply -f k8s/api.yaml
```

Wait for the deployments:

``` bash
kubectl rollout status deployment/postgres -n url-shortener
kubectl rollout status deployment/url-shortener-api -n url-shortener
```

Inspect the resources:

``` bash
kubectl get all -n url-shortener
kubectl get pvc -n url-shortener
```

### 6. Access the API

``` bash
minikube service url-shortener-api -n url-shortener
```

The root path `/` is not an API route and may return `404`. Test the
health endpoint by appending `/actuator/health` to the service URL.

Alternatively, use port forwarding:

``` bash
kubectl port-forward service/url-shortener-api 8081:8080 -n url-shortener
```

Then access:

``` text
http://localhost:8081/actuator/health
```

### 7. Stop Minikube

``` bash
minikube stop
```

## Project Structure

``` text
Project-DevOps/
├── .github/
│   └── workflows/
│       └── ci-cd.yml
├── k8s/
│   ├── namespace.yaml
│   ├── postgres.yaml
│   └── api.yaml
├── src/
│   ├── main/
│   │   ├── java/
│   │   │   └── com/devops/url_shortener/
│   │   └── resources/
│   │       ├── application.properties
│   │       └── logback-spring.xml
│   └── test/
├── prometheus.yml
├── Dockerfile
├── docker-compose.yml
├── .dockerignore
├── .env.example
├── mvnw
├── mvnw.cmd
├── pom.xml
└── README.md
```

## Useful Commands

  --------------------------------------------------------------------------------------------------
  Task                                Command
  ----------------------------------- --------------------------------------------------------------
  Run tests                           `./mvnw clean verify`

  Start Compose stack                 `docker compose up --build -d`

  View Compose services               `docker compose ps`

  Follow API logs                     `docker compose logs -f api`

  Stop Compose stack                  `docker compose down`

  View Kubernetes pods                `kubectl get pods -n url-shortener`

  View Kubernetes services            `kubectl get services -n url-shortener`

  View API logs in Kubernetes         `kubectl logs deployment/url-shortener-api -n url-shortener`

  Stop Minikube                       `minikube stop`
  --------------------------------------------------------------------------------------------------

------------------------------------------------------------------------

**Note:** This README documents the local development, Docker Compose,
observability, CI/CD, and Minikube workflows. Keep environment-specific
credentials in local environment files or secret stores, never in
committed source files.
