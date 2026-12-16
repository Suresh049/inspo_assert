package com.stanbic.botswana.assetmonitor.repository;

import com.stanbic.botswana.assetmonitor.model.LocationZone;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface LocationZoneRepository extends JpaRepository<LocationZone, Long> {
    Optional<LocationZone> findByZoneCode(String zoneCode);
}
