package com.inspoworks.ats.api.quality.repository;

import com.inspoworks.ats.api.quality.GrnItem;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface GrnItemRepository   extends JpaRepository<GrnItem, Integer> {
}
