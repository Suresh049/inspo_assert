package com.stanbic.botswana.assetmonitor.platform.service;

import com.stanbic.botswana.assetmonitor.platform.model.TokenBlacklist;
import com.stanbic.botswana.assetmonitor.platform.repository.TokenBlacklistRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.Instant;
import java.util.Optional;

/**
 * Persists and checks revoked JWT IDs (jti) (ported from FuelBee TokenBlacklistService).
 */
@Service
public class TokenBlacklistService {

    private final TokenBlacklistRepository repository;

    public TokenBlacklistService(TokenBlacklistRepository repository) {
        this.repository = repository;
    }

    @Transactional
    public void blacklistToken(String jti, String email, String orgId, Instant expiresAt, String reason) {
        if (jti == null || jti.isBlank()) {
            return;
        }
        Optional<TokenBlacklist> existing = repository.findByJti(jti);
        if (existing.isPresent()) {
            TokenBlacklist entry = existing.get();
            entry.setActive(true);
            entry.setRevokedAt(Instant.now());
            entry.setReason(reason);
            repository.save(entry);
            return;
        }
        TokenBlacklist entry = new TokenBlacklist();
        entry.setJti(jti);
        entry.setEmail(email != null ? email : "unknown");
        entry.setOrgId(orgId);
        entry.setExpiresAt(expiresAt != null ? expiresAt : Instant.now().plusSeconds(3600));
        entry.setReason(reason != null ? reason : "LOGOUT");
        entry.setRevokedAt(Instant.now());
        entry.setActive(true);
        repository.save(entry);
    }

    @Transactional
    public boolean isTokenBlacklisted(String jti) {
        if (jti == null || jti.isBlank()) {
            return false;
        }
        Optional<TokenBlacklist> entryOpt = repository.findByJti(jti);
        if (entryOpt.isEmpty()) {
            return false;
        }
        TokenBlacklist entry = entryOpt.get();
        if (!entry.isActive()) {
            return false;
        }
        if (entry.getExpiresAt() != null && entry.getExpiresAt().isBefore(Instant.now())) {
            entry.setActive(false);
            repository.save(entry);
            return false;
        }
        return true;
    }
}
