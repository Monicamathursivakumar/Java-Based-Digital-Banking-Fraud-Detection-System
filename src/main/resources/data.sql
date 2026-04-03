INSERT IGNORE INTO transactions (transaction_id, account_number, sender, receiver, amount, timestamp, location, device_id, transaction_type, status, fraud_flag) VALUES 
('TXN-101', 'ACCT-5555', 'John Doe', 'Amazon', 45.99, NOW(), 'New York, US', 'DEV-90210', 'CARD', 'APPROVED', false),
('TXN-102', 'ACCT-5555', 'John Doe', 'Starbucks', 5.50, NOW() - INTERVAL 1 HOUR, 'New York, US', 'DEV-90210', 'CARD', 'APPROVED', false),
('TXN-103', 'ACCT-5555', 'John Doe', 'Unknown Vendor', 5000.00, NOW() - INTERVAL 2 HOUR, 'Lagos, NG', 'DEV-99999', 'NETBANKING', 'DECLINED', true);

DELETE a1 FROM alerts a1
JOIN alerts a2
	ON a1.transaction_id = a2.transaction_id
 AND a1.rule_triggered = a2.rule_triggered
 AND a1.message = a2.message
 AND a1.alert_id > a2.alert_id
WHERE a1.transaction_id = 'TXN-103'
	AND a1.rule_triggered = 'HIGH_AMOUNT_FOREIGN_LOCATION';

INSERT INTO alerts (transaction_id, rule_triggered, risk_score, message, created_at)
SELECT 'TXN-103', 'HIGH_AMOUNT_FOREIGN_LOCATION', 95, 'Unusually high amount transaction ($5000) from new location (Lagos, NG)', NOW() - INTERVAL 2 HOUR
WHERE NOT EXISTS (
		SELECT 1
		FROM alerts
		WHERE transaction_id = 'TXN-103'
			AND rule_triggered = 'HIGH_AMOUNT_FOREIGN_LOCATION'
			AND message = 'Unusually high amount transaction ($5000) from new location (Lagos, NG)'
);
