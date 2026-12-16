package com.stanbic.botswana.assetmonitor.repository;

import com.stanbic.botswana.assetmonitor.model.LocationZone;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;
import java.util.Optional;

public interface LocationZoneRepository extends JpaRepository<LocationZone, Long> {
    Optional<LocationZone> findByZoneCode(String zoneCode);

    @Query("SELECT z FROM LocationZone z WHERE z.orgId = :orgId OR (:orgId = 'ORG-STANBIC-BW' AND z.orgId IS NULL)")
    List<LocationZone> findAllForTenant(@Param("orgId") String orgId);

    @Query("SELECT z FROM LocationZone z WHERE z.zoneCode = :zoneCode AND (z.orgId = :orgId OR (:orgId = 'ORG-STANBIC-BW' AND z.orgId IS NULL))")
    Optional<LocationZone> findByZoneCodeForTenant(@Param("zoneCode") String zoneCode, @Param("orgId") String orgId);

    @Query("SELECT COUNT(z) FROM LocationZone z WHERE z.orgId = :orgId OR (:orgId = 'ORG-STANBIC-BW' AND z.orgId IS NULL)")
    long countForTenant(@Param("orgId") String orgId);
}
