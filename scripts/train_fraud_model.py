#!/usr/bin/env python3
"""
Credit Card Fraud Detection Model Training Script
Trains a RandomForestClassifier using the Credit Card Fraud Detection dataset
Output: fraud_model.pkl
"""

import pandas as pd
import numpy as np
import pickle
import sys
from sklearn.ensemble import RandomForestClassifier
from sklearn.model_selection import train_test_split
from sklearn.preprocessing import StandardScaler
from sklearn.metrics import (
    classification_report, confusion_matrix, roc_auc_score, 
    precision_recall_curve, f1_score
)
import warnings
warnings.filterwarnings('ignore')


def load_dataset(csv_path):
    """Load and validate the creditcard.csv dataset"""
    print(f"Loading dataset from: {csv_path}")
    try:
        df = pd.read_csv(csv_path)
        print(f"Dataset shape: {df.shape}")
        print(f"Columns: {df.columns.tolist()}")
        return df
    except FileNotFoundError:
        print(f"ERROR: File not found: {csv_path}")
        sys.exit(1)
    except Exception as e:
        print(f"ERROR loading dataset: {e}")
        sys.exit(1)


def preprocess_data(df):
    """Preprocess features and target"""
    print("\n=== Data Preprocessing ===")
    
    # Extract features (V1-V28 and Amount) and target (Class)
    feature_cols = [f'V{i}' for i in range(1, 29)] + ['Amount']
    X = df[feature_cols].copy()
    y = df['Class'].copy()
    
    print(f"Features: {len(feature_cols)} columns")
    print(f"Target distribution: {y.value_counts().to_dict()}")
    print(f"Fraud rate: {y.mean()*100:.2f}%")
    
    # Standardize the features
    scaler = StandardScaler()
    X_scaled = scaler.fit_transform(X)
    
    print(f"Features shape after scaling: {X_scaled.shape}")
    print(f"Scaling stats - Mean: {X_scaled.mean():.4f}, Std: {X_scaled.std():.4f}")
    
    return X_scaled, y, scaler, feature_cols


def train_model(X_train, y_train):
    """Train RandomForestClassifier"""
    print("\n=== Model Training ===")
    
    model = RandomForestClassifier(
        n_estimators=100,
        max_depth=20,
        min_samples_split=10,
        min_samples_leaf=5,
        random_state=42,
        n_jobs=-1,
        class_weight='balanced'
    )
    
    print("Training RandomForestClassifier...")
    model.fit(X_train, y_train)
    
    print("✓ Model training completed")
    print(f"Number of trees: {model.n_estimators}")
    print(f"Feature importances (top 5):")
    for i, imp in enumerate(sorted(enumerate(model.feature_importances_), 
                                   key=lambda x: x[1], reverse=True)[:5]):
        print(f"  Feature {imp[0]}: {imp[1]:.4f}")
    
    return model


def evaluate_model(model, X_test, y_test):
    """Evaluate model on test dataset"""
    print("\n=== Model Evaluation ===")
    
    # Predictions
    y_pred = model.predict(X_test)
    y_pred_proba = model.predict_proba(X_test)[:, 1]
    
    # Metrics
    print(f"Accuracy: {model.score(X_test, y_test):.4f}")
    print(f"ROC-AUC: {roc_auc_score(y_test, y_pred_proba):.4f}")
    print(f"F1-Score: {f1_score(y_test, y_pred):.4f}")
    
    print("\nConfusion Matrix:")
    cm = confusion_matrix(y_test, y_pred)
    print(cm)
    print(f"True Negatives: {cm[0,0]}, False Positives: {cm[0,1]}")
    print(f"False Negatives: {cm[1,0]}, True Positives: {cm[1,1]}")
    
    print("\nClassification Report:")
    print(classification_report(y_test, y_pred, target_names=['Normal', 'Fraud']))
    
    return y_pred, y_pred_proba


def save_model(model, scaler, feature_cols, output_path='fraud_model.pkl'):
    """Save trained model and scaler"""
    print(f"\n=== Saving Model ===")
    
    model_package = {
        'model': model,
        'scaler': scaler,
        'feature_cols': feature_cols,
        'version': '1.0'
    }
    
    try:
        with open(output_path, 'wb') as f:
            pickle.dump(model_package, f)
        print(f"✓ Model saved to: {output_path}")
        print(f"  File size: {os.path.getsize(output_path) / 1024:.2f} KB")
        return True
    except Exception as e:
        print(f"ERROR saving model: {e}")
        return False


def main():
    """Main training pipeline"""
    print("="*60)
    print("Credit Card Fraud Detection Model Training")
    print("="*60)
    
    # Configuration
    CSV_PATH = sys.argv[1] if len(sys.argv) > 1 else 'creditcard.csv'
    MODEL_OUTPUT = sys.argv[2] if len(sys.argv) > 2 else 'fraud_model.pkl'
    TEST_SIZE = 0.2
    
    # Load and preprocess data
    df = load_dataset(CSV_PATH)
    X_scaled, y, scaler, feature_cols = preprocess_data(df)
    
    # Split dataset
    print(f"\n=== Data Splitting (Test: {TEST_SIZE*100}%) ===")
    X_train, X_test, y_train, y_test = train_test_split(
        X_scaled, y, test_size=TEST_SIZE, random_state=42, stratify=y
    )
    print(f"Training set: {X_train.shape[0]} samples")
    print(f"Test set: {X_test.shape[0]} samples")
    
    # Train model
    model = train_model(X_train, y_train)
    
    # Evaluate
    y_pred, y_pred_proba = evaluate_model(model, X_test, y_test)
    
    # Save
    save_model(model, scaler, feature_cols, MODEL_OUTPUT)
    
    print("\n" + "="*60)
    print("✓ Training pipeline completed successfully!")
    print("="*60)


if __name__ == '__main__':
    import os
    main()
