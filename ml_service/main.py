#!/usr/bin/env python3
"""
FastAPI Microservice for Fraud Detection Predictions
Loads the trained RandomForestClassifier model and exposes /predict endpoint
Usage: python main.py
Port: 5000
"""

from fastapi import FastAPI, HTTPException
from pydantic import BaseModel, Field
from typing import List, Optional
import pickle
import numpy as np
import logging
import sys
import time
from pathlib import Path

# Logging configuration
logging.basicConfig(
    level=logging.INFO,
    format='%(asctime)s - %(name)s - %(levelname)s - %(message)s'
)
logger = logging.getLogger(__name__)

# Initialize FastAPI app
app = FastAPI(
    title="Fraud Detection ML Service",
    description="Machine Learning prediction service for credit card fraud detection",
    version="1.0.0"
)

# Global model storage
MODEL_STATE = {
    'model': None,
    'scaler': None,
    'feature_cols': None,
    'loaded': False,
    'load_time': None,
    'error': None
}

# Request/Response models
class PredictionRequest(BaseModel):
    """Request body for fraud prediction"""
    amount: float = Field(..., description="Transaction amount")
    features: List[float] = Field(
        ..., 
        description="28 PCA features (V1-V28)",
        min_length=28,
        max_length=28
    )


class PredictionResponse(BaseModel):
    """Response body for fraud prediction"""
    fraud_probability: float = Field(..., description="Probability of fraud (0-1)")
    fraud_label: int = Field(..., description="Predicted class (0=Normal, 1=Fraud)")
    confidence: float = Field(..., description="Model confidence")
    processing_time_ms: float = Field(..., description="Prediction processing time")


class HealthResponse(BaseModel):
    """Health check response"""
    status: str
    model_loaded: bool
    version: str


def load_model(model_path='fraud_model.pkl'):
    """Load trained model and scaler from pickle file"""
    global MODEL_STATE
    
    try:
        logger.info(f"Loading model from: {model_path}")
        
        if not Path(model_path).exists():
            error_msg = f"Model file not found: {model_path}"
            logger.error(error_msg)
            MODEL_STATE['error'] = error_msg
            return False
        
        start_time = time.time()
        
        with open(model_path, 'rb') as f:
            package = pickle.load(f)
        
        MODEL_STATE['model'] = package['model']
        MODEL_STATE['scaler'] = package['scaler']
        MODEL_STATE['feature_cols'] = package['feature_cols']
        MODEL_STATE['loaded'] = True
        MODEL_STATE['load_time'] = time.time() - start_time
        
        logger.info(f"✓ Model loaded successfully in {MODEL_STATE['load_time']:.2f}s")
        logger.info(f"  Model version: {package.get('version', 'unknown')}")
        logger.info(f"  Model type: {type(MODEL_STATE['model']).__name__}")
        
        return True
        
    except Exception as e:
        error_msg = f"Failed to load model: {str(e)}"
        logger.error(error_msg)
        MODEL_STATE['error'] = error_msg
        MODEL_STATE['loaded'] = False
        return False


@app.on_event("startup")
def startup_event():
    """Load model on application startup"""
    logger.info("Starting Fraud Detection ML Service...")
    
    # Try to load model from current directory or default path
    model_paths = [
        'fraud_model.pkl',
        'ml_service/fraud_model.pkl',
        '/app/fraud_model.pkl'
    ]
    
    for path in model_paths:
        if load_model(path):
            logger.info(f"Model successfully loaded from: {path}")
            return
    
    logger.warning("⚠ No model file found in expected locations")
    logger.info("Service will attempt lazy loading on first prediction request")


@app.get("/health", response_model=HealthResponse)
def health_check():
    """Health check endpoint"""
    return HealthResponse(
        status="healthy" if MODEL_STATE['loaded'] else "degraded",
        model_loaded=MODEL_STATE['loaded'],
        version="1.0.0"
    )


@app.post("/predict", response_model=PredictionResponse)
def predict_fraud(request: PredictionRequest):
    """
    Predict fraud probability for a transaction
    
    Request: amount (float), features (List[float] with 28 PCA features V1-V28)
    Response: fraud_probability (0-1), fraud_label (0 or 1), confidence
    """
    start_time = time.time()
    
    # Lazy loading fallback
    if not MODEL_STATE['loaded']:
        logger.warning("Model not loaded, attempting lazy load...")
        if not load_model():
            raise HTTPException(
                status_code=503,
                detail=f"Model unavailable: {MODEL_STATE['error']}"
            )
    
    try:
        # Combine features with amount
        full_features = request.features + [request.amount]
        
        # Validate feature count
        if len(full_features) != 29:  # 28 PCA + 1 Amount
            raise HTTPException(
                status_code=400,
                detail=f"Expected 29 features (28 PCA + amount), got {len(full_features)}"
            )
        
        # Scale features using the saved scaler
        X_scaled = MODEL_STATE['scaler'].transform([full_features])
        
        # Get prediction and probability
        prediction = MODEL_STATE['model'].predict(X_scaled)[0]
        probability = MODEL_STATE['model'].predict_proba(X_scaled)[0]
        
        # Fraud probability is class 1 (index 1)
        fraud_prob = float(probability[1])
        fraud_label = int(prediction)
        
        # Confidence is the max probability
        confidence = float(max(probability))
        
        processing_time = (time.time() - start_time) * 1000  # Convert to ms
        
        logger.info(
            f"Prediction - Amount: ${request.amount:.2f}, "
            f"Fraud Prob: {fraud_prob:.4f}, Label: {fraud_label}, "
            f"Processing: {processing_time:.2f}ms"
        )
        
        return PredictionResponse(
            fraud_probability=fraud_prob,
            fraud_label=fraud_label,
            confidence=confidence,
            processing_time_ms=processing_time
        )
        
    except HTTPException:
        raise
    except Exception as e:
        logger.error(f"Prediction error: {str(e)}")
        raise HTTPException(
            status_code=500,
            detail=f"Prediction failed: {str(e)}"
        )


@app.get("/info")
def get_info():
    """Get model and service information"""
    return {
        "service": "Fraud Detection ML Service",
        "version": "1.0.0",
        "model_loaded": MODEL_STATE['loaded'],
        "model_type": type(MODEL_STATE['model']).__name__ if MODEL_STATE['model'] else "None",
        "feature_cols": MODEL_STATE['feature_cols'],
        "model_load_time_ms": MODEL_STATE['load_time'] * 1000 if MODEL_STATE['load_time'] else None,
        "error": MODEL_STATE['error']
    }


@app.post("/batch_predict")
def batch_predict(requests: List[PredictionRequest]):
    """
    Batch prediction endpoint for multiple transactions
    Returns list of predictions in same order as input
    """
    results = []
    for req in requests:
        try:
            result = predict_fraud(req)
            results.append(result)
        except Exception as e:
            logger.error(f"Batch prediction item failed: {str(e)}")
            results.append({
                "error": str(e),
                "fraud_probability": 0.0,
                "fraud_label": 0,
                "confidence": 0.0,
                "processing_time_ms": 0.0
            })
    return {"predictions": results}


if __name__ == '__main__':
    import uvicorn
    
    logger.info("Starting FastAPI server on http://0.0.0.0:5000")
    logger.info("API docs available at http://localhost:5000/docs")
    
    uvicorn.run(
        app,
        host='0.0.0.0',
        port=5000,
        log_level='info'
    )
