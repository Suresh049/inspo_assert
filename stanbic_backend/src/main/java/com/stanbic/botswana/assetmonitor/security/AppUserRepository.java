package com.stanbic.botswana.assetmonitor.security;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface AppUserRepository extends JpaRepository<AppUser, Long> {

    Optional<AppUser> findByEmailIgnoreCase(String email);

    Optional<AppUser> findByActivationToken(String activationToken);

    boolean existsByEmailIgnoreCase(String email);

    List<AppUser> findByOrgIdOrderByFullNameAsc(String orgId);

    List<AppUser> findAllByOrderByOrgIdAscFullNameAsc();
}
