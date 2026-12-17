package com.stanbic.botswana.assetmonitor.security;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

@Service
public class EmailService {

    private static final Logger log = LoggerFactory.getLogger(EmailService.class);

    private final JavaMailSender mailSender;

    @Value("${spring.mail.username:noreply@stanbic.co.bw}")
    private String fromAddress;

    @Value("${app.frontend.url:http://localhost:5173}")
    private String frontendUrl;

    public EmailService(@Autowired(required = false) JavaMailSender mailSender) {
        this.mailSender = mailSender;
    }

    public void sendActivationEmail(String toEmail, String fullName, String orgName, String activationToken) {
        String subject = "Activate Your Stanbic Asset Monitor Account";
        String activationLink = frontendUrl + "/#/activate?token=" + activationToken;
        String body = String.format(
                "Hello %s,\n\nYour organization (%s) has been registered on Stanbic Live Fixed Asset Monitor.\n"
                        + "Please activate your account using the link below (valid for 24 hours):\n%s\n\n"
                        + "Or use activation token: %s\n\nRegards,\nStanbic Asset Monitor Team",
                fullName, orgName, activationLink, activationToken);
        sendEmail(toEmail, subject, body);
    }

    public void sendPasswordResetEmail(String toEmail, String fullName, String resetToken) {
        String subject = "Password Reset Request - Stanbic Asset Monitor";
        String body = String.format(
                "Hello %s,\n\nWe received a request to reset your password.\n"
                        + "Use the following reset token (valid for 15 minutes): %s\n\n"
                        + "If you did not request this, please ignore this email.\n\nRegards,\nStanbic Asset Monitor Team",
                fullName, resetToken);
        sendEmail(toEmail, subject, body);
    }

    private void sendEmail(String to, String subject, String text) {
        if (mailSender == null) {
            log.info("[EMAIL-DEV-FALLBACK] To: {} | Subject: {} | Body:\n{}", to, subject, text);
            return;
        }
        try {
            SimpleMailMessage message = new SimpleMailMessage();
            message.setFrom(fromAddress == null || fromAddress.isBlank() ? "noreply@stanbic.co.bw" : fromAddress);
            message.setTo(to);
            message.setSubject(subject);
            message.setText(text);
            mailSender.send(message);
            log.info("Email sent to {} with subject '{}'", to, subject);
        } catch (Exception ex) {
            log.warn("Failed to send email to {} (falling back to log): {}", to, ex.getMessage());
            log.info("[EMAIL-FALLBACK] To: {} | Subject: {} | Body:\n{}", to, subject, text);
        }
    }
}
