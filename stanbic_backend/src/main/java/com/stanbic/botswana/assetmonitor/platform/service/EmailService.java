package com.stanbic.botswana.assetmonitor.platform.service;

import com.stanbic.botswana.assetmonitor.platform.model.EmailLog;
import com.stanbic.botswana.assetmonitor.platform.repository.EmailLogRepository;
import com.stanbic.botswana.assetmonitor.platform.model.EmailTemplate;
import com.stanbic.botswana.assetmonitor.platform.repository.EmailTemplateRepository;
import jakarta.mail.internet.MimeMessage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

/**
 * HTML templated email service with email logging (ported from FuelBee EmailServiceImpl).
 */
@Service
public class EmailService {

    private static final Logger log = LoggerFactory.getLogger(EmailService.class);

    private final JavaMailSender mailSender;
    private final EmailTemplateRepository templateRepo;
    private final EmailLogRepository emailLogRepo;
    private final TemplateProcessorService templateProcessor;

    @Value("${app.email.from:noreply@stanbic.co.bw}")
    private String fromAddress;

    @Value("${app.email.from-name:Stanbic Asset Monitor}")
    private String fromName;

    @Value("${app.email.support-email:assetops@stanbic.co.bw}")
    private String supportEmail;

    @Value("${spring.mail.host:}")
    private String smtpHost;

    @Value("${app.frontend.url:http://localhost:5173}")
    private String frontendUrl;

    public EmailService(
            @Autowired(required = false) JavaMailSender mailSender,
            EmailTemplateRepository templateRepo,
            EmailLogRepository emailLogRepo,
            TemplateProcessorService templateProcessor) {
        this.mailSender = mailSender;
        this.templateRepo = templateRepo;
        this.emailLogRepo = emailLogRepo;
        this.templateProcessor = templateProcessor;
    }

    public boolean isMailConfigured() {
        return mailSender != null && smtpHost != null && !smtpHost.isBlank();
    }

    public void sendActivationEmail(String toEmail, String fullName, String orgName, String activationToken) {
        String activationUrl = frontendUrl + "/#/activate?token=" + activationToken;
        Map<String, Object> vars = new HashMap<>();
        vars.put("fullName", fullName);
        vars.put("orgName", orgName);
        vars.put("activationUrl", activationUrl);
        vars.put("activationToken", activationToken);
        vars.put("expiryHours", 24);
        vars.put("supportEmail", supportEmail);

        sendTemplatedEmail(
                toEmail,
                "welcome-and-verification-email",
                vars,
                "Activate Your Stanbic Asset Monitor Account",
                "<p>Hello " + fullName + ", activate your account at <a href=\"" + activationUrl + "\">" + activationUrl + "</a></p>"
        );
    }

    public void sendPasswordResetEmail(String toEmail, String fullName, String orgName, String resetToken, String resetCode, long expiryHours) {
        String resetUrl = frontendUrl + "/#/reset-password?token=" + resetToken + "&email=" + toEmail;
        Map<String, Object> vars = new HashMap<>();
        vars.put("fullName", fullName);
        vars.put("orgName", orgName != null ? orgName : "Stanbic Asset Monitor");
        vars.put("resetUrl", resetUrl);
        vars.put("resetCode", resetCode);
        vars.put("expiryHours", expiryHours);
        vars.put("supportEmail", supportEmail);

        sendTemplatedEmail(
                toEmail,
                "password-reset-email",
                vars,
                "Reset Your Password - Stanbic Asset Monitor",
                "<p>Hello " + fullName + ", your password reset code is <strong>" + resetCode + "</strong> or use <a href=\"" + resetUrl + "\">Reset Password</a></p>"
        );
    }

    public void sendMfaOtpEmail(String toEmail, String fullName, String otpCode, int expiryMinutes) {
        Map<String, Object> vars = new HashMap<>();
        vars.put("fullName", fullName);
        vars.put("otpCode", otpCode);
        vars.put("expiryMinutes", expiryMinutes);
        vars.put("supportEmail", supportEmail);

        sendTemplatedEmail(
                toEmail,
                "mfa-otp-email",
                vars,
                "Your Stanbic Asset Monitor Verification Code",
                "<p>Hello " + fullName + ", your verification code is <strong>" + otpCode + "</strong>.</p>"
        );
    }

    public void sendPasswordChangedEmail(String toEmail, String fullName) {
        Map<String, Object> vars = new HashMap<>();
        vars.put("fullName", fullName);
        vars.put("changedAt", Instant.now().toString());
        vars.put("supportEmail", supportEmail);

        sendTemplatedEmail(
                toEmail,
                "password-changed-email",
                vars,
                "Security Notice: Your Password Was Changed",
                "<p>Hello " + fullName + ", your password was recently changed.</p>"
        );
    }

    public void sendAccountLockoutEmail(String toEmail, String fullName, String ipAddress, long lockoutSeconds) {
        Map<String, Object> vars = new HashMap<>();
        vars.put("fullName", fullName);
        vars.put("ipAddress", ipAddress != null ? ipAddress : "unknown");
        vars.put("lockoutSeconds", lockoutSeconds);
        vars.put("supportEmail", supportEmail);

        sendTemplatedEmail(
                toEmail,
                "account-lockout-email",
                vars,
                "Security Alert: Account Temporarily Locked",
                "<p>Hello " + fullName + ", your account was temporarily locked for " + lockoutSeconds + "s.</p>"
        );
    }

    public void sendTemplatedEmail(
            String toEmail,
            String templateName,
            Map<String, Object> variables,
            String fallbackSubject,
            String fallbackHtml) {
        String subject = fallbackSubject;
        String htmlBody = fallbackHtml;

        Optional<EmailTemplate> tplOpt = templateRepo.findByTemplateNameAndActiveTrue(templateName);
        if (tplOpt.isPresent()) {
            EmailTemplate tpl = tplOpt.get();
            subject = templateProcessor.process(tpl.getTemplateSubject(), variables);
            htmlBody = templateProcessor.process(tpl.getTemplateBody(), variables);
        }

        sendHtmlEmail(toEmail, templateName, subject, htmlBody);
    }

    private void sendHtmlEmail(String to, String templateName, String subject, String htmlBody) {
        if (!isMailConfigured()) {
            log.info("[EMAIL-DEV-FALLBACK] To: {} | Template: {} | Subject: {}", to, templateName, subject);
            saveLog(to, templateName, subject, "DEV_FALLBACK", null);
            return;
        }
        try {
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");
            String senderEmail = (fromAddress == null || fromAddress.isBlank()) ? "noreply@stanbic.co.bw" : fromAddress;
            helper.setFrom(senderEmail, fromName != null && !fromName.isBlank() ? fromName : "Stanbic Asset Monitor");
            helper.setTo(to);
            helper.setSubject(subject);
            helper.setText(htmlBody, true);
            mailSender.send(message);
            log.info("HTML email sent to {} using template '{}'", to, templateName);
            saveLog(to, templateName, subject, "SENT", null);
        } catch (Exception ex) {
            log.warn("Failed to send HTML email to {} (falling back to log): {}", to, ex.getMessage());
            saveLog(to, templateName, subject, "FAILED", truncate(ex.getMessage(), 500));
        }
    }

    private void saveLog(String to, String templateName, String subject, String status, String error) {
        try {
            EmailLog entry = new EmailLog();
            entry.setRecipientEmail(to);
            entry.setTemplateName(templateName);
            entry.setSubject(truncate(subject, 250));
            entry.setStatus(status);
            entry.setErrorMessage(error);
            entry.setSentAt(Instant.now());
            emailLogRepo.save(entry);
        } catch (Exception ignored) {
            // Do not fail auth flow if email log persistence fails
        }
    }

    private static String truncate(String s, int max) {
        if (s == null) return null;
        return s.length() <= max ? s : s.substring(0, max);
    }
}
