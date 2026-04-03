# Java-Based Digital Banking Fraud Detection System

A production-style fraud detection platform for digital banking workflows, built with a Java Spring Boot core and a Python FastAPI machine learning service.

This project detects suspicious transactions in real time using configurable rules, ML scoring, and hybrid decision logic, then surfaces decisions through dashboards, APIs, and alerting channels.

## 1. Solution Highlights

- Real-time fraud evaluation for manual, API, and simulated transactions
- Three detection modes: RULE_BASED, ML_BASED, HYBRID
- ML service integration with graceful fallback scorer when ML endpoint is unavailable
- High-risk alerting with email notifications and rich alert metadata
- Dataset ingestion pipeline for historical transaction records
- Operations dashboard with live feed, risk distribution, and model-insight analytics
- Employee administration and lightweight session-based authentication flows

## 2. Detailed Features

### 2.1 Fraud Detection Engine

- Rule-based risk scoring with configurable thresholds:
	- High amount detection
	- Unusual location detection using country codes
	- High-frequency transaction window checks
- ML probability scoring through FastAPI predict endpoint
- Hybrid decisioning that combines rule and ML outcomes for stronger detection coverage
- Per-transaction decision metadata:
	- Fraud flag
	- Approval or decline status
	- Detection method source
	- ML probability and prediction label

### 2.2 ML Service and Reliability

- FastAPI microservice endpoints:
	- GET /health
	- POST /predict
	- GET /info
	- POST /batch_predict
- Startup model loading plus lazy loading fallback
- Feature-vector validation for 28 PCA features plus amount
- Built-in fallback score calculator on Java side when ML service is disabled or unreachable
- Health check support for runtime status monitoring

### 2.3 Transaction Ingestion and Processing

- Ingestion paths:
	- REST API transaction submission
	- Manual transaction entry page and endpoint
	- Scheduled simulation engine
- Manual transaction guardrails:
	- Required fields and amount validation
	- Default values for transaction type, sender, receiver, device, and location
	- Auto-generated transaction ID when missing
- Role-aware restrictions:
	- Analyst users are view-only for mutating transaction actions

### 2.4 Simulation Engine

- Scheduled synthetic transaction generation
- Configurable high-risk and medium-risk traffic ratios
- Optional CSV-backed simulation using historical records
- Realistic event shaping with varied amounts, locations, merchants, and transaction types
- Automatic feed into the same production fraud-evaluation pipeline

### 2.5 Dataset Management

- CSV upload endpoint for historical data
- File-path load endpoint for local dataset ingestion
- Dataset statistics endpoint for quality and balance checks
- Dataset clear endpoint for reset workflows
- Uses historical transaction data to support ML workflows and simulation realism

### 2.6 Alerting and Notification

- Fraud alert creation with rule trigger, risk score, and explanatory message
- Configurable email notification threshold for high-risk events
- HTML email template with transaction context and incident-action link
- Event source labeling to distinguish Manual, Simulation, and Dataset or API origins
- Alert views for investigation and operational review

### 2.7 Dashboards and Analytics

- Web pages for:
	- Landing
	- Login and register
	- Dashboard
	- Operations
	- Transactions
	- Alerts
	- ML insights
	- Manual transaction input
	- Employee management
- API-driven dashboard analytics including:
	- Fraud-rate overview
	- Live transaction rows
	- Rule distribution
	- Region risk heatmap
	- Time-series normal vs fraud trends
	- Confusion-matrix-based ML metrics (accuracy, precision, recall)
	- Transaction detail drill-down endpoint

### 2.8 Access and Employee Administration

- Session-based login, register, and logout flows
- In-memory employee administration service with seeded users
- Admin and analyst role model
- Protection against removing the last admin account

## 3. Technology Stack

### Backend

- Java 21
- Spring Boot 3.x
- Spring Data JPA
- Thymeleaf
- Maven

### Machine Learning Service

- Python 3.9+
- FastAPI
- scikit-learn
- NumPy
- Pydantic

### Data and Infrastructure

- MySQL 8 for production profile
- H2 for development profile
- Docker and Docker Compose support

## 4. Repository Structure

```text
fraud-detection-system/
|- src/main/java/com/bank/fraud/
|  |- controller/                    # MVC and REST controllers
|  |- model/                         # Entities and data models
|  |- repository/                    # Persistence interfaces
|  |- service/                       # Detection, simulation, alerts, ML integration
|  `- FraudDetectionApplication.java
|- src/main/resources/
|  |- application.properties         # App profiles and feature configuration
|  |- schema.sql                     # Database schema
|  |- data.sql                       # Initial data
|  `- templates/                     # Thymeleaf views
|- ml_service/
|  |- main.py                        # FastAPI ML service
|  |- requirements.txt               # Python dependencies
|  `- setup.py
|- scripts/
|  |- train_fraud_model.py           # Model training pipeline
|  `- test_api.sh                    # API smoke testing helper
|- docker-compose.yml
|- Dockerfile
|- pom.xml
|- mvnw
|- mvnw.cmd
`- README.md
```

## 5. Key Endpoints

### Web Routes

- GET /login
- GET /register
- GET /dashboard
- GET /operations
- GET /transactions
- GET /alerts
- GET /ml-insights
- GET /manual-transaction
- GET /admin/employees

### Transaction and Simulation APIs

- POST /api/transactions
- GET /api/transactions
- POST /transactions/manual
- POST /api/simulation/toggle
- GET /api/simulation/status

### Dataset APIs

- POST /api/dataset/upload
- POST /api/dataset/load
- GET /api/dataset/stats
- DELETE /api/dataset/clear

### Dashboard APIs

- GET /api/dashboard/overview
- GET /api/dashboard/ml-insights
- GET /api/dashboard/transaction/{id}

### Test and Utility APIs

- GET /api/test/send-test-email

### ML Service APIs (Port 5000)

- GET /health
- POST /predict
- GET /info
- POST /batch_predict

## 6. Configuration

Important runtime properties are managed in src/main/resources/application.properties.

Core options include:

- fraud.detection.mode
- fraud.ml.threshold
- fraud.rules.high-frequency.limit
- fraud.rules.high-frequency.window-minutes
- fraud.rules.unusual-location-codes
- fraud.alert.email-risk-threshold
- ml.service.url
- ml.service.enabled
- ml.service.fallback.enabled

Profiles:

- dev profile uses in-memory H2
- prod profile uses MySQL

## 7. Local Setup

1. Install prerequisites:
	 - Java 21
	 - Maven 3.9 or higher
	 - Python 3.9 or higher
	 - MySQL 8
2. Configure DB and email settings in application.properties.
3. Install Python dependencies:

```bash
pip install -r ml_service/requirements.txt
```

4. Optional model training:

```bash
python scripts/train_fraud_model.py creditcard.csv ml_service/fraud_model.pkl
```

5. Start the ML service:

```bash
cd ml_service
python main.py
```

6. Start Spring Boot app from project root:

```bash
mvn clean spring-boot:run
```

7. Access:

- Application dashboard: http://localhost:8080/dashboard
- ML docs: http://localhost:5000/docs

## 8. Docker

Run full stack locally:

```bash
docker compose up --build
```

## 9. Security and Operational Notes

- Do not commit real credentials to source control.
- Use environment variables for SMTP credentials and sensitive runtime settings.
- Ensure mail recipient and report URL values are configured for your environment.
- Keep generated artifacts and datasets excluded through .gitignore.

## 10. License

This project is licensed under the MIT License. © 2026 Monica
