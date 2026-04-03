# Fraud Detection System

Enterprise-style fraud detection platform built with Spring Boot and a Python ML service. The system supports real-time transaction simulation, rule-based and ML-based fraud scoring, and multi-page operational dashboards.

## Features

- Hybrid fraud detection (`RULE_BASED`, `ML_BASED`, `HYBRID`)
- Spring Boot web app with operational dashboard and admin workflows
- FastAPI microservice for ML inference (`/predict`, `/health`, `/info`)
- Transaction simulation and alerting pipeline
- Thymeleaf multi-page UI for banking operations
- MySQL persistence for transactions, alerts, and historical data

## Tech Stack

- Java 21
- Spring Boot 3.5.x
- Spring Data JPA + Hibernate
- Thymeleaf + Bootstrap + Chart.js
- Python 3.9+
- FastAPI + scikit-learn
- MySQL 8
- Docker + Docker Compose

## Repository Structure

```text
fraud-detection-system/
|- src/
|  |- main/
|  |  |- java/com/bank/fraud/
|  |  |  |- controller/          # REST + MVC controllers
|  |  |  |- model/               # JPA entities
|  |  |  |- repository/          # Spring Data repositories
|  |  |  `- service/             # Business logic and integrations
|  |  `- resources/
|  |     |- application.properties
|  |     |- schema.sql
|  |     |- data.sql
|  |     `- templates/           # Thymeleaf pages
|- ml_service/
|  |- main.py                    # FastAPI app for model inference
|  |- requirements.txt
|  `- Dockerfile
|- scripts/
|  |- train_fraud_model.py       # Model training utility
|  `- test_api.sh
|- docker-compose.yml
|- Dockerfile
|- pom.xml
|- mvnw / mvnw.cmd
|- license.txt
`- README.md
```

## Prerequisites

- Java 21
- Maven 3.9+ (or use `mvnw`)
- Python 3.9+
- MySQL 8 running locally
- `creditcard.csv` dataset (Kaggle credit card fraud dataset)

## Quick Start

1. Train the ML model

```bash
pip install -r ml_service/requirements.txt
python scripts/train_fraud_model.py creditcard.csv ml_service/fraud_model.pkl
```

2. Start ML service

```bash
cd ml_service
python main.py
```

3. Start Spring Boot app (new terminal)

```bash
./mvnw clean spring-boot:run -DskipTests
```

4. Open the dashboard

`http://localhost:8080/dashboard`

## Useful Endpoints

- `GET /dashboard`
- `GET /transactions`
- `GET /alerts`
- `POST /api/transactions`
- `POST /api/simulation/toggle`
- `GET /api/simulation/status`
- `POST /api/dataset/upload`
- `POST /api/dataset/load`
- `GET /api/dataset/stats`

## Docker (Optional)

```bash
docker compose up --build
```

## Configuration Notes

- Review DB and ML service configuration in `src/main/resources/application.properties`.
- Do not commit real secrets (DB passwords, API keys) into source control.
- Keep local dataset files and build artifacts out of git.

## GitHub Push Checklist

1. Ensure remote is configured:

```bash
git remote add origin <your-github-repo-url>
```

2. Commit and push:

```bash
git add .
git commit -m "Initialize fraud detection system with structured README"
git push -u origin <branch-name>
```
