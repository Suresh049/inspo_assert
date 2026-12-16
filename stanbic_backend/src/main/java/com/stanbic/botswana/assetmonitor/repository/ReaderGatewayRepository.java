package com.stanbic.botswana.assetmonitor.repository;

import com.stanbic.botswana.assetmonitor.model.ReaderGateway;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;
import java.util.Optional;

public interface ReaderGatewayRepository extends JpaRepository<ReaderGateway, Long> {
    Optional<ReaderGateway> findByReaderCode(String readerCode);

    @Query("SELECT r FROM ReaderGateway r WHERE r.orgId = :orgId OR (:orgId = 'ORG-STANBIC-BW' AND r.orgId IS NULL)")
    List<ReaderGateway> findAllForTenant(@Param("orgId") String orgId);

    @Query("SELECT r FROM ReaderGateway r WHERE r.readerCode = :readerCode AND (r.orgId = :orgId OR (:orgId = 'ORG-STANBIC-BW' AND r.orgId IS NULL))")
    Optional<ReaderGateway> findByReaderCodeForTenant(@Param("readerCode") String readerCode, @Param("orgId") String orgId);
}
