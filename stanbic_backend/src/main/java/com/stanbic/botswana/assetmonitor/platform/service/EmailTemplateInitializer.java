package com.stanbic.botswana.assetmonitor.platform.service;

import com.stanbic.botswana.assetmonitor.platform.model.EmailTemplate;
import com.stanbic.botswana.assetmonitor.platform.repository.EmailTemplateRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import java.time.Instant;

/**
 * Seeds FuelBee-style HTML email templates branded for Stanbic Live Asset Monitor.
 */
@Component
@Order(1)
public class EmailTemplateInitializer implements CommandLineRunner {

    private final EmailTemplateRepository templateRepo;

    public EmailTemplateInitializer(EmailTemplateRepository templateRepo) {
        this.templateRepo = templateRepo;
    }

    @Override
    public void run(String... args) {
        upsertIfMissing(
                "welcome-and-verification-email",
                "AUTH",
                "Activate Your Stanbic Asset Monitor Account - {{orgName}}",
                wrapHtml("Activate Your Account",
                        "<h2>Hello {{fullName}}</h2>"
                                + "<p>Your organization <strong>{{orgName}}</strong> has been registered on <strong>Stanbic Live Fixed Asset Monitor</strong>.</p>"
                                + "<p>Please activate your account to complete setup and access your workspace.</p>"
                                + "<p><a href=\"{{activationUrl}}\" class=\"btn\">Activate Account</a></p>"
                                + "<div class=\"note\">This activation link expires in <strong>{{expiryHours}} hours</strong>.<br/>"
                                + "Activation token: <code>{{activationToken}}</code></div>"
                                + "<p class=\"muted\">Need help? <a href=\"mailto:{{supportEmail}}\">{{supportEmail}}</a></p>"),
                "{\"fullName\":\"User full name\",\"orgName\":\"Organization name\",\"activationUrl\":\"Full activation URL\",\"activationToken\":\"Activation token\",\"expiryHours\":\"Hours until expiry\",\"supportEmail\":\"Support email\"}"
        );

        upsertIfMissing(
                "password-reset-email",
                "AUTH",
                "Reset Your Password - Stanbic Asset Monitor",
                wrapHtml("Reset Your Password",
                        "<h2>Hello {{fullName}}</h2>"
                                + "<p>We received a request to reset your password for <strong>{{orgName}}</strong>.</p>"
                                + "<p><a href=\"{{resetUrl}}\" class=\"btn\">Reset Password</a></p>"
                                + "<div class=\"note\">Verification code: <strong style=\"font-size:16px;letter-spacing:2px;\">{{resetCode}}</strong><br/>"
                                + "This request expires in <strong>{{expiryHours}} hour(s)</strong>. If you didn't request this, please ignore this email.</div>"
                                + "<p class=\"muted\">Need help? <a href=\"mailto:{{supportEmail}}\">{{supportEmail}}</a></p>"),
                "{\"fullName\":\"User full name\",\"orgName\":\"Organization name\",\"resetUrl\":\"Password reset URL with token\",\"resetCode\":\"6-digit verification code\",\"expiryHours\":\"Hours until expiry\",\"supportEmail\":\"Support email\"}"
        );

        upsertIfMissing(
                "mfa-otp-email",
                "AUTH",
                "Your Stanbic Asset Monitor Verification Code",
                wrapHtml("Two-Factor Verification",
                        "<h2>Hello {{fullName}}</h2>"
                                + "<p>Use the verification code below to complete your sign-in to <strong>Stanbic Live Fixed Asset Monitor</strong>.</p>"
                                + "<div class=\"note\" style=\"text-align:center;font-size:22px;font-weight:700;letter-spacing:4px;\">{{otpCode}}</div>"
                                + "<p>This code is valid for <strong>{{expiryMinutes}} minutes</strong>. Do not share it with anyone.</p>"
                                + "<p class=\"muted\">If you did not attempt to sign in, contact <a href=\"mailto:{{supportEmail}}\">{{supportEmail}}</a> immediately.</p>"),
                "{\"fullName\":\"User full name\",\"otpCode\":\"6-digit MFA code\",\"expiryMinutes\":\"Minutes until expiry\",\"supportEmail\":\"Support email\"}"
        );

        upsertIfMissing(
                "member-invitation-email",
                "AUTH",
                "Welcome to {{orgName}} - Join Stanbic Asset Monitor",
                wrapHtml("Team Invitation",
                        "<h2>Hi {{fullName}}</h2>"
                                + "<p>You've been invited to join <strong>{{orgName}}</strong> as <strong>{{roleLabel}}</strong>.</p>"
                                + "<p><a href=\"{{invitationUrl}}\" class=\"btn\">Accept Invitation</a></p>"
                                + "<div class=\"note\">Invitation expires in {{expiryHours}} hours.</div>"
                                + "<p class=\"muted\">Email: {{email}} &middot; <a href=\"mailto:{{supportEmail}}\">Support</a></p>"),
                "{\"fullName\":\"Invited member name\",\"orgName\":\"Organization name\",\"roleLabel\":\"Assigned role\",\"invitationUrl\":\"Invitation URL\",\"expiryHours\":\"Hours until expiry\",\"email\":\"Member email\",\"supportEmail\":\"Support email\"}"
        );

        upsertIfMissing(
                "password-changed-email",
                "SECURITY",
                "Security Notice: Your Password Was Changed",
                wrapHtml("Password Updated",
                        "<h2>Hello {{fullName}}</h2>"
                                + "<p>Your password for <strong>Stanbic Live Fixed Asset Monitor</strong> was changed on <strong>{{changedAt}}</strong>.</p>"
                                + "<div class=\"note\">If you made this change, no further action is needed. If you did not authorize this change, contact your administrator immediately.</div>"
                                + "<p class=\"muted\">Support: <a href=\"mailto:{{supportEmail}}\">{{supportEmail}}</a></p>"),
                "{\"fullName\":\"User full name\",\"changedAt\":\"Timestamp of change\",\"supportEmail\":\"Support email\"}"
        );

        upsertIfMissing(
                "account-lockout-email",
                "SECURITY",
                "Security Alert: Account Temporarily Locked",
                wrapHtml("Account Locked",
                        "<h2>Hello {{fullName}}</h2>"
                                + "<p>Your account was temporarily locked due to multiple failed sign-in attempts from IP <strong>{{ipAddress}}</strong>.</p>"
                                + "<div class=\"note\">Lockout duration: <strong>{{lockoutSeconds}} seconds</strong>. You may retry after the lockout expires or contact your Security Administrator.</div>"
                                + "<p class=\"muted\">Support: <a href=\"mailto:{{supportEmail}}\">{{supportEmail}}</a></p>"),
                "{\"fullName\":\"User full name\",\"ipAddress\":\"Client IP address\",\"lockoutSeconds\":\"Lockout duration in seconds\",\"supportEmail\":\"Support email\"}"
        );
    }

    private void upsertIfMissing(String name, String category, String subject, String body, String variables) {
        if (templateRepo.findByTemplateName(name).isPresent()) {
            return;
        }
        Instant now = Instant.now();
        EmailTemplate tpl = new EmailTemplate();
        tpl.setTemplateName(name);
        tpl.setCategory(category);
        tpl.setTemplateSubject(subject);
        tpl.setTemplateBody(body);
        tpl.setVariables(variables);
        tpl.setActive(true);
        tpl.setCreatedAt(now);
        tpl.setUpdatedAt(now);
        templateRepo.save(tpl);
    }

    private static String wrapHtml(String title, String innerHtml) {
        return "<!DOCTYPE html>\n"
                + "<html lang=\"en\">\n"
                + "<head>\n"
                + "<meta charset=\"UTF-8\">\n"
                + "<meta name=\"viewport\" content=\"width=device-width, initial-scale=1.0\">\n"
                + "<title>" + title + "</title>\n"
                + "<style>\n"
                + "body{font-family:'Segoe UI',Arial,sans-serif;background:#f3f4f4;margin:0;padding:0;color:#1f2937;}\n"
                + ".wrapper{max-width:520px;margin:0 auto;padding:24px 16px;}\n"
                + ".header{background-image:linear-gradient(135deg,#0b1210 0%,#132316 100%);border-radius:10px 10px 0 0;padding:22px 26px;display:flex;align-items:center;}\n"
                + ".logo{width:34px;height:34px;background:#4f9d4f;border-radius:8px;display:inline-block;text-align:center;line-height:34px;color:#fff;font-weight:700;font-size:15px;margin-right:12px;}\n"
                + ".brand h1{color:#fff;margin:0;font-size:17px;}\n"
                + ".brand p{color:#9ca3af;margin:2px 0 0;font-size:11px;}\n"
                + ".content{background:#ffffff;padding:26px;border:1px solid #e5e7eb;border-top:none;border-radius:0 0 10px 10px;}\n"
                + ".content h2{font-size:17px;margin-top:0;}\n"
                + ".btn{display:inline-block;background:#4f9d4f;color:#ffffff !important;padding:11px 26px;border-radius:6px;text-decoration:none;font-weight:600;font-size:14px;margin:14px 0;}\n"
                + ".note{background:#f4f8f3;border-left:3px solid #4f9d4f;padding:12px 14px;border-radius:4px;font-size:13px;color:#374151;margin:16px 0;}\n"
                + ".muted{color:#6b7280;font-size:12px;}\n"
                + ".footer{text-align:center;padding:18px 10px;font-size:11px;color:#9ca3af;}\n"
                + ".footer a{color:#4f9d4f;text-decoration:none;}\n"
                + "a{color:#4f9d4f;}\n"
                + "code{background:#f1f5f9;padding:2px 6px;border-radius:4px;font-size:12px;}\n"
                + "</style>\n"
                + "</head>\n"
                + "<body>\n"
                + "<div class=\"wrapper\">\n"
                + "<div class=\"header\"><span class=\"logo\">S</span><div class=\"brand\"><h1>Stanbic Asset Monitor</h1><p>Live Fixed Asset Monitoring &amp; Security</p></div></div>\n"
                + "<div class=\"content\">\n"
                + innerHtml + "\n"
                + "</div>\n"
                + "<div class=\"footer\"><p>Stanbic Bank Botswana &middot; Live Fixed Asset Monitor</p></div>\n"
                + "</div>\n"
                + "</body>\n"
                + "</html>";
    }
}
