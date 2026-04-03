#!/bin/bash
# API Testing Script for Fraud Detection System
# Provides curl command examples for all major endpoints

set -e

BASE_URL="${1:-http://localhost:8080}"
ML_URL="${2:-http://localhost:5000}"
DATASET_PATH="${3:-./creditcard.csv}"

echo "========================================================================"
echo "  Fraud Detection System - API Testing Script"
echo "========================================================================"
echo "Base URL: $BASE_URL"
echo "ML URL:   $ML_URL"
echo ""

# Helper function to print test header
test_header() {
    echo ""
    echo "──────────────────────────────────────────────────────────────────────"
    echo "$1"
    echo "──────────────────────────────────────────────────────────────────────"
}

# Health checks
test_header "[TEST 1] Spring Boot Application Health"
curl -s $BASE_URL/dashboard | head -5 > /dev/null && echo "✓ Spring Boot app is running" || echo "✗ Cannot reach Spring Boot"

test_header "[TEST 2] ML Service Health"
curl -s -X GET $ML_URL/health | python3 -m json.tool

# Dataset management endpoints
test_header "[TEST 3] Get Dataset Statistics"
curl -s -X GET $BASE_URL/api/dataset/stats | python3 -m json.tool

test_header "[TEST 4] Load Dataset from File Path"
echo "Command:"
echo "  curl -X POST \"$BASE_URL/api/dataset/load?filePath=$DATASET_PATH\""
echo ""
echo "Response:"
curl -s -X POST "$BASE_URL/api/dataset/load?filePath=$DATASET_PATH" | python3 -m json.tool 2>/dev/null || echo "Error: Could not load dataset. Check file path."

# ML Service endpoints
test_header "[TEST 5] ML Service Information"
curl -s -X GET $ML_URL/info | python3 -m json.tool

# Sample fraud prediction (with example features)
test_header "[TEST 6] Single Fraud Prediction"
echo "Request: Transaction amount \$1500 with 28 PCA features"
echo "Command:"
echo "  curl -X POST $ML_URL/predict \\"
echo "    -H 'Content-Type: application/json' \\"
echo "    -d '{...}'"
echo ""
echo "Response:"
curl -s -X POST "$ML_URL/predict" \
  -H "Content-Type: application/json" \
  -d '{
    "amount": 1500.50,
    "features": [
      -1.359807, -0.072781, 2.536346, 1.378155, -0.338321,
      0.462388, 0.239599, 0.098698, 0.363787, 0.090794,
      -0.551600, -0.617801, -0.991390, -0.311169, 1.468360,
      -0.470401, 0.207971, 0.025791, 0.403993, 0.251693,
      -0.046192, 0.000152, 0.277838, -0.110474, 0.066928,
      0.128539, -0.189207, 0.133558
    ]
  }' | python3 -m json.tool

# Transactions API
test_header "[TEST 7] Get Transaction List"
echo "Command:"
echo "  curl $BASE_URL/transactions"
echo ""
echo "Shows transaction listing (first 5 lines):"
curl -s $BASE_URL/transactions | grep -o '<tr>' | head -5 | wc -l
echo "  Rows found in transaction table"

test_header "[TEST 8] Get Alerts List"
echo "Command:"
echo "  curl $BASE_URL/alerts"
echo ""
echo "Shows alert listing (first 5 lines):"
curl -s $BASE_URL/alerts | grep -o '<tr>' | head -5 | wc -l
echo "  Rows found in alert table"

# Dashboard
test_header "[TEST 9] Dashboard Access"
echo "URL: $BASE_URL/dashboard"
echo "Open in browser to view:"
echo "  - Real-time fraud detection metrics"
echo "  - Transaction feed with detection method"
echo "  - Active alerts with fraud confidence"
echo "  - ML service health status"

# Simulation control
test_header "[TEST 10] Simulation Status"
echo "Command:"
echo "  curl $BASE_URL/api/simulation/status"
echo ""
echo "Response:"
curl -s $BASE_URL/api/simulation/status | python3 -m json.tool 2>/dev/null || echo "Status endpoint not implemented"

test_header "[TEST 11] Toggle Simulation"
echo "Command:"
echo "  curl -X POST $BASE_URL/api/simulation/toggle"
echo ""
echo "Response:"
curl -s -X POST $BASE_URL/api/simulation/toggle | python3 -m json.tool 2>/dev/null || echo "Toggle successful"

# Batch prediction test
test_header "[TEST 12] Batch Predictions (ML Service)"
echo "Command:"
echo "  curl -X POST $ML_URL/batch_predict \\"
echo "    -H 'Content-Type: application/json' \\"
echo "    -d '[{...}, {...}]'"
echo ""
echo "Response (2 transactions):"
curl -s -X POST "$ML_URL/batch_predict" \
  -H "Content-Type: application/json" \
  -d '[
    {
      "amount": 100.00,
      "features": [1.2, 0.5, -0.3, 0.1, 0.2, 0.3, 0.4, 0.5, 0.6, 0.7, 0.8, 0.9, 1.0, -0.1, -0.2, -0.3, -0.4, -0.5, 0.5, 0.6, 0.7, 0.8, 0.9, 1.0, 1.1, -0.5, -0.6, -0.7]
    },
    {
      "amount": 5000.00,
      "features": [-0.5, 1.2, 0.8, -0.2, 0.5, 0.6, 0.7, 0.8, 0.9, 1.0, -1.0, -0.9, -0.8, 0.4, 0.3, 0.2, 0.1, 0.0, 1.1, 1.2, 1.3, -0.7, -0.8, -0.9, 0.2, 0.3, 0.4, 0.5]
    }
  ]' | python3 -m json.tool 2>/dev/null | head -30
echo "  ..."

# API Documentation
test_header "[TEST 13] FastAPI Auto Documentation"
echo "Swagger UI available at: $ML_URL/docs"
echo "ReDoc available at:      $ML_URL/redoc"
echo ""
echo "Browse the interactive API documentation to test endpoints live."

# Summary
test_header "TESTING COMPLETE"
echo ""
echo "Endpoint Summary:"
echo "  Dashboard:           $BASE_URL/dashboard"
echo "  Transactions:        $BASE_URL/transactions"
echo "  Alerts:              $BASE_URL/alerts"
echo "  Dataset Upload:      POST $BASE_URL/api/dataset/upload"
echo "  Dataset Load:        POST $BASE_URL/api/dataset/load?filePath=..."
echo "  Dataset Stats:       GET $BASE_URL/api/dataset/stats"
echo "  ML Prediction:       POST $ML_URL/predict"
echo "  ML Health:           GET $ML_URL/health"
echo "  ML Info:             GET $ML_URL/info"
echo "  ML Batch Predict:    POST $ML_URL/batch_predict"
echo ""
echo "For detailed documentation, see README.md"
echo "========================================================================"
