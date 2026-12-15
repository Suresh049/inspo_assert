package com.inspoworks.ats.api.quality.repository;


import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.inspoworks.ats.api.quality.WarehouseMaster;

@Repository
public interface WarehouseMasterRepository
        extends JpaRepository<WarehouseMaster, Long> {

    Optional<WarehouseMaster> findByWarehouseCode(String warehouseCode);

    boolean existsByWarehouseCode(String warehouseCode);
}
