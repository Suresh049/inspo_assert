package com.inspoworks.ats.api.quality.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.inspoworks.ats.api.masters.model.InspectionImage;

@Repository
public interface InspectionImageRepository extends JpaRepository<InspectionImage, Long>{
	 Optional<InspectionImage> findByFileId(String fileId);
}
