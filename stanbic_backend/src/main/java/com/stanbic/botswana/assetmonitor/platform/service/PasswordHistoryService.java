package com.stanbic.botswana.assetmonitor.platform.service;

import com.stanbic.botswana.assetmonitor.platform.model.PasswordHistory;
import com.stanbic.botswana.assetmonitor.platform.repository.PasswordHistoryRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.Instant;
import java.util.List;

/**
 * Prevents reuse of recent passwords (ported from FuelBee PasswordHistoryService).
 */
@Service
public class PasswordHistoryService {

    private final PasswordHistoryRepository repository;
    private final PasswordEncoder passwordEncoder;

    @Value("${app.auth.password.history.limit:3}")
    private int historyLimit;

    public PasswordHistoryService(PasswordHistoryRepository repository, PasswordEncoder passwordEncoder) {
        this.repository = repository;
        this.passwordEncoder = passwordEncoder;
    }

    public boolean isPasswordReused(Long userId, String rawPassword) {
        if (userId == null || rawPassword == null || historyLimit <= 0) {
            return false;
        }
        List<PasswordHistory> recent = repository.findByUserIdOrderByCreatedAtDesc(userId);
        int count = Math.min(historyLimit, recent.size());
        for (int i = 0; i < count; i++) {
            if (passwordEncoder.matches(rawPassword, recent.get(i).getPasswordHash())) {
                return true;
            }
        }
        return false;
    }

    @Transactional
    public void recordPassword(Long userId, String passwordHash) {
        if (userId == null || passwordHash == null || passwordHash.isBlank()) {
            return;
        }
        PasswordHistory entry = new PasswordHistory();
        entry.setUserId(userId);
        entry.setPasswordHash(passwordHash);
        entry.setCreatedAt(Instant.now());
        repository.save(entry);
    }

    public int getHistoryLimit() {
        return historyLimit;
    }
}
