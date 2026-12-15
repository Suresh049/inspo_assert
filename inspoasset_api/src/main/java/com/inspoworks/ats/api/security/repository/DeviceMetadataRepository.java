package com.inspoworks.ats.api.security.repository;

import java.util.List;
import org.springframework.stereotype.Repository;
import com.inspoworks.ats.api.base.repository.BaseRepository;
import com.inspoworks.ats.api.security.model.DeviceMetadata;

@Repository
public interface DeviceMetadataRepository extends BaseRepository<DeviceMetadata, Long> {

    List<DeviceMetadata> findByUserId(String userId);
}
