#!/usr/bin/env python3
"""
Setup script for Fraud Detection System with ML
Configures Python environment, trains model, and provides next steps
"""

import os
import sys
import subprocess
import platform
from pathlib import Path


def print_header(text):
    """Print formatted header"""
    print("\n" + "="*70)
    print(f"  {text}")
    print("="*70)


def print_step(step_num, text):
    """Print step indicator"""
    print(f"\n[STEP {step_num}] {text}")


def check_python():
    """Check Python version"""
    print_step(1, "Checking Python Installation")
    
    version = sys.version_info
    print(f"  Python version: {version.major}.{version.minor}.{version.micro}")
    
    if version.major < 3 or (version.major == 3 and version.minor < 9):
        print("  ERROR: Python 3.9+ required")
        return False
    
    print("  ✓ Python version OK")
    return True


def check_dependencies():
    """Check for required tools"""
    print_step(2, "Checking Required Tools")
    
    tools = {
        'git': 'Git version control',
        'java': 'Java runtime (should be Java 21)',
        'mvn': 'Maven build tool',
        'mysql': 'MySQL database client'
    }
    
    found = []
    missing = []
    
    for tool, description in tools.items():
        try:
            if tool == 'mysql':
                # Check for mysql command
                result = subprocess.run(['mysql', '--version'], capture_output=True)
            else:
                result = subprocess.run([tool, '--version'], capture_output=True)
            
            if result.returncode == 0:
                found.append(tool)
                print(f"  ✓ {description}")
            else:
                missing.append(tool)
                print(f"  ✗ {description} - NOT FOUND")
        except FileNotFoundError:
            missing.append(tool)
            print(f"  ✗ {description} - NOT FOUND")
    
    if missing:
        print(f"\n  WARNING: Missing tools: {', '.join(missing)}")
        print("  These are required for the complete setup.")
        return False
    
    return True


def setup_python_env():
    """Setup Python virtual environment and install dependencies"""
    print_step(3, "Setting up Python Environment")
    
    venv_path = Path('venv')
    
    # Create virtual environment
    if not venv_path.exists():
        print("  Creating virtual environment...")
        subprocess.run([sys.executable, '-m', 'venv', str(venv_path)], check=True)
        print("  ✓ Virtual environment created")
    else:
        print("  ✓ Virtual environment already exists")
    
    # Get activation script path
    if platform.system() == 'Windows':
        activate_script = venv_path / 'Scripts' / 'activate.bat'
        pip_exe = venv_path / 'Scripts' / 'pip.exe'
    else:
        activate_script = venv_path / 'bin' / 'activate'
        pip_exe = venv_path / 'bin' / 'pip'
    
    # Install requirements
    print("\n  Installing Python dependencies...")
    ml_requirements = Path('ml_service/requirements.txt')
    
    if ml_requirements.exists():
        subprocess.run([str(pip_exe), 'install', '-r', str(ml_requirements)], check=True)
        print("  ✓ Dependencies installed")
    else:
        print("  ✗ requirements.txt not found")
        return False
    
    return True


def check_dataset():
    """Check for creditcard.csv"""
    print_step(4, "Checking for Training Dataset")
    
    dataset_path = Path('creditcard.csv')
    
    if dataset_path.exists():
        size_mb = dataset_path.stat().st_size / (1024*1024)
        print(f"  ✓ Found creditcard.csv ({size_mb:.2f} MB)")
        return True
    else:
        print("  ✗ creditcard.csv NOT FOUND")
        print("\n  Download from: https://www.kaggle.com/datasets/mlg-ulb/creditcardfraud")
        print("  Save to project root as: creditcard.csv")
        return False


def train_model():
    """Train the ML model"""
    print_step(5, "Training ML Model")
    
    script_path = Path('scripts/train_fraud_model.py')
    dataset_path = Path('creditcard.csv')
    model_output = Path('ml_service/fraud_model.pkl')
    
    if not script_path.exists():
        print("  ✗ train_fraud_model.py not found")
        return False
    
    if not dataset_path.exists():
        print("  ✗ creditcard.csv not found - skipping training")
        return False
    
    print(f"  Training model from {dataset_path}...")
    print("  This may take 1-2 minutes...")
    
    try:
        result = subprocess.run(
            [sys.executable, str(script_path), str(dataset_path), str(model_output)],
            capture_output=False,
            text=True
        )
        
        if result.returncode == 0 and model_output.exists():
            size_mb = model_output.stat().st_size / (1024*1024)
            print(f"  ✓ Model trained successfully ({size_mb:.2f} MB)")
            return True
        else:
            print("  ✗ Model training failed")
            return False
    except Exception as e:
        print(f"  ✗ Error running training script: {e}")
        return False


def check_maven_build():
    """Check if Maven project builds"""
    print_step(6, "Checking Maven Build")
    
    print("  Running: mvn clean compile -q")
    
    try:
        result = subprocess.run(
            ['mvn', 'clean', 'compile', '-q'],
            capture_output=True,
            text=True
        )
        
        if result.returncode == 0:
            print("  ✓ Maven project compiles successfully")
            return True
        else:
            print("  ✗ Maven compilation failed")
            if result.stderr:
                print(f"  Error: {result.stderr[:200]}")
            return False
    except FileNotFoundError:
        print("  ⚠ Maven not found - skipping build check")
        return True


def print_next_steps():
    """Print next steps for user"""
    print_header("SETUP COMPLETE - Next Steps")
    
    print("""
1. START THE ML SERVICE (Terminal 1)
   ─────────────────────────────────
   cd ml_service
   python main.py
   
   Expected: FastAPI running on http://0.0.0.0:5000

2. START SPRING BOOT APP (Terminal 2)
   ──────────────────────────────────
   mvn clean spring-boot:run -DskipTests
   
   Expected: Application running on http://localhost:8080

3. LOAD DATASET (Terminal 3)
   ─────────────────────────
   # Wait for app to start, then:
   curl -X POST -F "file=@creditcard.csv" \\
     http://localhost:8080/api/dataset/upload
   
   # Or load from path:
   curl -X POST "http://localhost:8080/api/dataset/load?filePath=$PWD/creditcard.csv"

4. ENABLE SIMULATION
   ──────────────────
   curl -X POST http://localhost:8080/api/simulation/toggle

5. VIEW DASHBOARD
   ──────────────
   Open browser: http://localhost:8080/dashboard

CONFIGURATION
─────────────
Detection mode can be changed in: src/main/resources/application.properties
  fraud.detection.mode = RULE_BASED | ML_BASED | HYBRID

Documentation: See README.md for complete details
""")


def main():
    """Main setup flow"""
    print_header("Fraud Detection System - ML Setup")
    
    checks_passed = []
    
    # Run checks
    checks_passed.append(("Python", check_python()))
    checks_passed.append(("Dependencies", check_dependencies()))
    checks_passed.append(("Dataset", check_dataset()))
    
    # Only proceed with Python setup if Python check passed
    if checks_passed[0][1]:
        checks_passed.append(("Python Environment", setup_python_env()))
        checks_passed.append(("Model Training", train_model()))
    
    checks_passed.append(("Maven Build", check_maven_build()))
    
    # Print summary
    print_header("SETUP SUMMARY")
    
    all_passed = True
    for check_name, passed in checks_passed:
        status = "✓" if passed else "✗"
        print(f"  {status} {check_name}")
        if not passed and check_name not in ["Dependencies", "Dataset", "Model Training"]:
            all_passed = False
    
    # Print next steps
    print_next_steps()
    
    if not all_passed:
        print("WARNING: Some critical checks failed. Please fix before proceeding.")
    
    print_header("Setup Complete!")


if __name__ == '__main__':
    main()
