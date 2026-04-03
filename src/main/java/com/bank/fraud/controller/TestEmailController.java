package com.bank.fraud.controller;

import com.bank.fraud.model.Transaction;
import com.bank.fraud.service.EmailAlertService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDateTime;
import java.util.Map;

@RestController
@RequestMapping("/api/test")
@RequiredArgsConstructor
@Slf4j
public class TestEmailController {

    private final EmailAlertService emailAlertService;

    @GetMapping("/send-test-email")
    public ResponseEntity<Map<String, String>> sendTestEmail() {
        try {
            Transaction testTx = Transaction.builder()
                    .transactionId("TEST-EMAIL-" + System.currentTimeMillis())
                    .accountNumber("ACCT-TEST-9999")
                    .sender("Test Sender")
                    .receiver("Test Receiver")
                    .amount(35000.00)
                    .location("Lagos, NG")
                    .deviceId("DEV-TEST")
                    .transactionType("NETBANKING")
                    .timestamp(LocalDateTime.now())
                    .status("DECLINED")
                    .fraudFlag(true)
                    .build();

            boolean sent = emailAlertService.sendHighRiskAlert(testTx, 95);

            if (!sent) {
                log.warn("Test email failed to send for transaction {}", testTx.getTransactionId());
                return ResponseEntity.status(500).body(Map.of(
                        "error", "Email was not sent. Check SMTP_USERNAME/SMTP_APP_PASSWORD and mail logs.",
                        "transaction", testTx.getTransactionId()
                ));
            }

            log.info("Test email sent successfully");
            return ResponseEntity.ok(Map.of("status", "Test email sent to admin7973@gmail.com", "transaction", testTx.getTransactionId()));
        } catch (Exception e) {
            log.error("Test email failed: {}", e.getMessage(), e);
            return ResponseEntity.status(500).body(Map.of("error", "Failed to send test email: " + e.getMessage()));
        }
    }
}
