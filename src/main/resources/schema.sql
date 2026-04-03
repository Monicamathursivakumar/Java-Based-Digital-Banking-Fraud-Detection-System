-- Historical transactions table for ML training dataset
CREATE TABLE IF NOT EXISTS historical_transactions (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    time INT NOT NULL,
    amount DOUBLE NOT NULL,
    fraud_label BOOLEAN NOT NULL,
    v1 DOUBLE, v2 DOUBLE, v3 DOUBLE, v4 DOUBLE, v5 DOUBLE,
    v6 DOUBLE, v7 DOUBLE, v8 DOUBLE, v9 DOUBLE, v10 DOUBLE,
    v11 DOUBLE, v12 DOUBLE, v13 DOUBLE, v14 DOUBLE, v15 DOUBLE,
    v16 DOUBLE, v17 DOUBLE, v18 DOUBLE, v19 DOUBLE, v20 DOUBLE,
    v21 DOUBLE, v22 DOUBLE, v23 DOUBLE, v24 DOUBLE, v25 DOUBLE,
    v26 DOUBLE, v27 DOUBLE, v28 DOUBLE,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_fraud_label (fraud_label),
    INDEX idx_time (time)
);

-- Extended transactions table to store ML predictions (MySQL-compatible idempotent changes)
SET @sql = IF(
    (SELECT COUNT(*) FROM information_schema.columns
     WHERE table_schema = DATABASE() AND table_name = 'transactions' AND column_name = 'ml_probability') = 0,
    'ALTER TABLE transactions ADD COLUMN ml_probability DOUBLE DEFAULT 0.0',
    'SELECT 1'
);
PREPARE stmt FROM @sql;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @sql = IF(
    (SELECT COUNT(*) FROM information_schema.columns
     WHERE table_schema = DATABASE() AND table_name = 'transactions' AND column_name = 'ml_prediction') = 0,
    'ALTER TABLE transactions ADD COLUMN ml_prediction INT DEFAULT 0',
    'SELECT 1'
);
PREPARE stmt FROM @sql;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @sql = IF(
    (SELECT COUNT(*) FROM information_schema.columns
     WHERE table_schema = DATABASE() AND table_name = 'transactions' AND column_name = 'detection_method') = 0,
    'ALTER TABLE transactions ADD COLUMN detection_method VARCHAR(50) DEFAULT ''RULE_BASED''',
    'SELECT 1'
);
PREPARE stmt FROM @sql;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

-- Extended alerts table to include ML confidence (MySQL-compatible idempotent changes)
SET @sql = IF(
    (SELECT COUNT(*) FROM information_schema.columns
     WHERE table_schema = DATABASE() AND table_name = 'alerts' AND column_name = 'ml_confidence') = 0,
    'ALTER TABLE alerts ADD COLUMN ml_confidence DOUBLE DEFAULT 0.0',
    'SELECT 1'
);
PREPARE stmt FROM @sql;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @sql = IF(
    (SELECT COUNT(*) FROM information_schema.columns
     WHERE table_schema = DATABASE() AND table_name = 'alerts' AND column_name = 'detection_source') = 0,
    'ALTER TABLE alerts ADD COLUMN detection_source VARCHAR(50) DEFAULT ''RULE_BASED''',
    'SELECT 1'
);
PREPARE stmt FROM @sql;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;
