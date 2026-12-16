package com.stanbic.botswana.assetmonitor.repository;

import com.stanbic.botswana.assetmonitor.model.ReaderGateway;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface ReaderGatewayRepository extends JpaRepository<ReaderGateway, Long> {
    Optional<ReaderGateway> findByReaderCode(String readerCode);
}
