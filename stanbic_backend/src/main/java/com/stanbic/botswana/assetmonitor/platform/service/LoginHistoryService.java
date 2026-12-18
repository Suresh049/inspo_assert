package com.stanbic.botswana.assetmonitor.platform.service;

import com.stanbic.botswana.assetmonitor.platform.model.AppUser;
import com.stanbic.botswana.assetmonitor.platform.model.LoginHistory;
import com.stanbic.botswana.assetmonitor.platform.repository.LoginHistoryRepository;
import com.stanbic.botswana.assetmonitor.platform.security.SecurityResponseMapper;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.stereotype.Service;
import java.time.Instant;
import java.util.List;

/**
 * Records authentication events for audit and security monitoring (ported from FuelBee LoginHistoryService).
 */
@Service
public class LoginHistoryService {

    private final LoginHistoryRepository repository;

    public LoginHistoryService(LoginHistoryRepository repository) {
        this.repository = repository;
    }

    public void recordEvent(
            AppUser user,
            String email,
            String orgId,
            String eventType,
            HttpServletRequest request,
            String failureReason) {
        LoginHistory entry = new LoginHistory();
        entry.setUserId(user != null ? user.getId() : null);
        entry.setOrgId(orgId != null ? orgId : (user != null ? user.getOrgId() : null));
        entry.setEmail(email != null ? email.trim().toLowerCase() : (user != null ? user.getEmail() : "unknown"));
        entry.setEventType(eventType);
        entry.setIpAddress(request != null ? SecurityResponseMapper.extractClientIp(request) : null);
        String ua = request != null ? request.getHeader("User-Agent") : null;
        if (ua != null && ua.length() > 500) {
            ua = ua.substring(0, 500);
        }
        entry.setUserAgent(ua);
        entry.setFailureReason(failureReason);
        entry.setCreatedAt(Instant.now());
        repository.save(entry);
    }

    public List<LoginHistory> getByOrg(String orgId) {
        return repository.findTop50ByOrgIdOrderByCreatedAtDesc(orgId);
    }

    public List<LoginHistory> getByEmail(String email) {
        return repository.findTop50ByEmailIgnoreCaseOrderByCreatedAtDesc(email);
    }
}
