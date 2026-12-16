package com.stanbic.botswana.assetmonitor.security;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface UserSessionRepository extends JpaRepository<UserSession, String> {

    Optional<UserSession> findBySessionId(String sessionId);

    List<UserSession> findByOrgIdOrderByCreatedAtDesc(String orgId);

    List<UserSession> findByUserIdOrderByCreatedAtDesc(Long userId);

    List<UserSession> findByUserIdAndStatus(Long userId, String status);
}
