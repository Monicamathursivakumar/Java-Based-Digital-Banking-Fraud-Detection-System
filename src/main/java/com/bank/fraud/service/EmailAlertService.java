package com.bank.fraud.service;

import com.bank.fraud.model.Transaction;
import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;

import java.time.format.DateTimeFormatter;

@Service
@RequiredArgsConstructor
@Slf4j
public class EmailAlertService {

    private final JavaMailSender mailSender;

    @Value("${fraud.alert.to-email:}")
    private String alertRecipient;

    @Value("${spring.mail.username:}")
    private String fromEmail;

    @Value("${fraud.alert.report-url:https://bank.example.com/report-fraud}")
    private String reportFraudUrl;

    public boolean sendHighRiskAlert(Transaction transaction, int riskScore) {
        if (alertRecipient == null || alertRecipient.isBlank()) {
            log.warn("Skipping fraud email for {} because fraud.alert.to-email is not configured", transaction.getTransactionId());
        return false;
      }

      if (fromEmail == null || fromEmail.isBlank()) {
        log.error("Cannot send fraud email for {} because SMTP_USERNAME is not set", transaction.getTransactionId());
        return false;
        }

        log.info("📧 Attempting to send fraud alert email for transaction {}", transaction.getTransactionId());
        log.info("📧 SMTP Config - Host: smtp.gmail.com, Port: 587, From: {}, To: {}", fromEmail, alertRecipient);

        try {
            MimeMessage mimeMessage = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(mimeMessage, true, "UTF-8");

            String source = resolveEventSource(transaction);
            String subject = "[IMPORTANT] High-Risk " + source + " Alert - " + safe(transaction.getTransactionId());
            helper.setTo(alertRecipient);
            helper.setSubject(subject);
            if (fromEmail != null && !fromEmail.isBlank()) {
                helper.setFrom(fromEmail);
            }
            helper.setText(buildHtml(transaction, riskScore, source), true);

            mailSender.send(mimeMessage);
            log.info("✅ Fraud alert email SENT successfully for transaction {} to {}", transaction.getTransactionId(), alertRecipient);
            return true;
        } catch (MessagingException ex) {
            log.error("❌ Failed to compose fraud alert email for {}: {}", transaction.getTransactionId(), ex.getMessage(), ex);
            return false;
        } catch (Exception ex) {
            log.error("❌ Failed to send fraud alert email for {}: {}", transaction.getTransactionId(), ex.getMessage(), ex);
            return false;
        }
    }

    private String buildHtml(Transaction tx, int riskScore, String eventSource) {
        String ts = tx.getTimestamp() == null
                ? "N/A"
                : tx.getTimestamp().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));

        String detectionMethod = tx.getDetectionMethod() == null || tx.getDetectionMethod().isBlank()
                ? "RULE_BASED"
                : tx.getDetectionMethod();

        String amount = String.format("$%.2f", tx.getAmount());

        return """
                <html>
                  <body style=\"margin:0;padding:0;background:#f3f6fb;font-family:Arial,sans-serif;color:#1f2937;\">
                    <div style=\"max-width:760px;margin:24px auto;border:1px solid #e5e7eb;border-radius:14px;overflow:hidden;background:#ffffff;\">
                      <div style=\"background:linear-gradient(90deg,#9f1239 0%%,#b91c1c 55%%,#dc2626 100%%);color:#ffffff;padding:18px 22px;\">
                        <div style=\"font-size:12px;font-weight:700;letter-spacing:.08em;opacity:.95;\">IMPORTANT SECURITY NOTICE</div>
                        <h2 style=\"margin:6px 0 0 0;font-size:24px;line-height:1.2;\">&#9888; High-Risk Transaction Detected</h2>
                        <p style=\"margin:7px 0 0 0;opacity:.93;\">Immediate analyst action is required for this event.</p>
                      </div>
                      <div style=\"padding:20px 22px;\">
                        <div style=\"margin:0 0 14px 0;padding:12px 14px;background:#fff1f2;border:1px solid #fecdd3;border-radius:10px;color:#9f1239;font-weight:700;\">
                          &#10071; IMPORTANT: This transaction crossed the high-risk threshold and was automatically blocked.
                        </div>
                        <p style=\"margin:0 0 14px 0;font-size:14px;color:#334155;\">An automatic fraud alert has been triggered by the risk engine for a <b>%s</b> event.</p>
                        <table style=\"width:100%%;border-collapse:collapse;border:1px solid #e5e7eb;\">
                          <tr><td style=\"padding:10px;border:1px solid #e5e7eb;background:#f8fafc;font-weight:700;width:40%%;\">&#128204; Transaction ID</td><td style=\"padding:10px;border:1px solid #e5e7eb;font-weight:700;\">%s</td></tr>
                          <tr><td style=\"padding:10px;border:1px solid #e5e7eb;background:#f8fafc;font-weight:700;\">&#128274; Event Source</td><td style=\"padding:10px;border:1px solid #e5e7eb;\">%s</td></tr>
                          <tr><td style=\"padding:10px;border:1px solid #e5e7eb;background:#f8fafc;font-weight:700;\">&#128179; Account Number</td><td style=\"padding:10px;border:1px solid #e5e7eb;\">%s</td></tr>
                          <tr><td style=\"padding:10px;border:1px solid #e5e7eb;background:#f8fafc;font-weight:700;\">&#128181; Amount</td><td style=\"padding:10px;border:1px solid #e5e7eb;\">%s</td></tr>
                          <tr><td style=\"padding:10px;border:1px solid #e5e7eb;background:#f8fafc;font-weight:700;\">&#128200; Risk Score</td><td style=\"padding:10px;border:1px solid #e5e7eb;color:#b91c1c;font-weight:700;\">%d / 100 (HIGH)</td></tr>
                          <tr><td style=\"padding:10px;border:1px solid #e5e7eb;background:#f8fafc;font-weight:700;\">&#129514; Detection Method</td><td style=\"padding:10px;border:1px solid #e5e7eb;\">%s</td></tr>
                          <tr><td style=\"padding:10px;border:1px solid #e5e7eb;background:#f8fafc;font-weight:700;\">&#127760; Location</td><td style=\"padding:10px;border:1px solid #e5e7eb;\">%s</td></tr>
                          <tr><td style=\"padding:10px;border:1px solid #e5e7eb;background:#f8fafc;font-weight:700;\">&#128337; Timestamp</td><td style=\"padding:10px;border:1px solid #e5e7eb;\">%s</td></tr>
                        </table>
                        <p style=\"margin:16px 0 12px 0;padding:12px;background:#fff7ed;border:1px solid #fed7aa;border-radius:8px;color:#9a3412;font-weight:700;\">
                          &#9888; Priority: High. Please review this alert immediately and follow your incident workflow.
                        </p>
                        <a href=\"%s\" style=\"display:inline-block;background:#dc2626;color:#ffffff;text-decoration:none;padding:12px 18px;border-radius:8px;font-weight:700;\">Open Incident / Report Fraud</a>
                      </div>
                    </div>
                  </body>
                </html>
                """.formatted(
                safe(eventSource),
                safe(tx.getTransactionId()),
                safe(eventSource),
                maskAccountNumber(tx.getAccountNumber()),
                amount,
                riskScore,
                safe(detectionMethod),
                safe(tx.getLocation()),
                ts,
                safe(reportFraudUrl)
        );
    }

    private String resolveEventSource(Transaction transaction) {
        if (transaction == null || transaction.getTransactionId() == null) {
            return "Dataset/API";
        }

        String txId = transaction.getTransactionId();
        if (txId.startsWith("UI-")) {
            return "Manual Transaction";
        }
        if (txId.startsWith("SIM-")) {
            return "Simulation Event";
        }
        return "Dataset/API";
    }

    private String maskAccountNumber(String accountNumber) {
        if (accountNumber == null || accountNumber.isBlank()) {
            return "N/A";
        }
        String normalized = accountNumber.trim();
        int len = normalized.length();
        if (len <= 4) {
            return "*".repeat(len);
        }
        return "*".repeat(len - 4) + normalized.substring(len - 4);
    }

    private String safe(String value) {
        return value == null || value.isBlank() ? "N/A" : value;
    }
}
