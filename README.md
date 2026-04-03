# Fraud Detection System

Full-stack fraud detection platform combining:
- Spring Boot for transaction processing, dashboards, and APIs
- FastAPI for machine learning fraud scoring
- MySQL for transactional and historical data storage

The system supports rule-based, ML-based, and hybrid fraud detection modes.

## Features

- Real-time transaction simulation and scoring
- Fraud alert generation with confidence metadata
- CSV dataset loading for historical transaction training data
- FastAPI model inference endpoint (`/predict`) and health endpoint (`/health`)
- Dashboard and operations pages built with Thymeleaf templates

## Tech Stack

- Java 21
- Spring Boot 3.x
- Maven
- Python 3.9+
- FastAPI + scikit-learn
- MySQL 8

## Repository Structure

```text
fraud-detection-system/
|- src/main/java/com/bank/fraud/
|  |- controller/                    # MVC + REST controllers
|  |- model/                         # JPA entities / domain models
|  |- repository/                    # Spring Data repositories
|  |- service/                       # Business and fraud logic
|  `- FraudDetectionApplication.java
|- src/main/resources/
|  |- application.properties         # Main app configuration
|  |- schema.sql                     # Database schema
|  |- data.sql                       # Seed data
|  `- templates/                     # Thymeleaf UI templates
|- ml_service/
|  |- main.py                        # FastAPI app
|  |- requirements.txt               # Python dependencies
|  `- setup.py
|- scripts/
|  |- train_fraud_model.py           # Model training script
|  `- test_api.sh
|- docker-compose.yml                # Multi-service local stack
|- Dockerfile                        # Spring Boot container
|- pom.xml                           # Maven project config
`- README.md
```

## Prerequisites

1. Java 21
2. Maven 3.9+
3. Python 3.9+
4. MySQL 8

## Local Setup

1. Clone and enter the repository.
2. Configure database settings in `src/main/resources/application.properties`.
3. Install Python dependencies for the ML service:

```bash
pip install -r ml_service/requirements.txt
```

4. (Optional but recommended) Train model from dataset:

```bash
python scripts/train_fraud_model.py creditcard.csv ml_service/fraud_model.pkl
```

5. Start ML service:

```bash
cd ml_service
python main.py
```

6. Start Spring Boot app (from project root):

```bash
mvn clean spring-boot:run
```

7. Open app:

- Dashboard: `http://localhost:8080/dashboard`
- ML service docs: `http://localhost:5000/docs`

## Docker (Optional)

```bash
docker compose up --build
```

## Important Notes

- Keep credentials out of source control. Use environment variables or local-only config overrides.
- Large/generated files such as `target/`, model binaries, and dataset files are intentionally ignored via `.gitignore`.

## License

See `license.txt`.
