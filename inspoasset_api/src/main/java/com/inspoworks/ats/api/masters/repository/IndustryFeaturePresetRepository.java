package com.inspoworks.ats.api.masters.repository;

import java.util.Optional;

import org.springframework.stereotype.Repository;

import com.inspoworks.ats.api.base.repository.BaseRepository;
import com.inspoworks.ats.api.masters.model.IndustryFeaturePreset;

@Repository
public interface IndustryFeaturePresetRepository extends BaseRepository<IndustryFeaturePreset, String> {

	Optional<IndustryFeaturePreset> findByIndustry(String industry);

}
