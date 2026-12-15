package com.inspoworks.ats.api.masters.repository;

import java.util.List;

import org.springframework.stereotype.Repository;

import com.inspoworks.ats.api.base.repository.BaseRepository;
import com.inspoworks.ats.api.masters.model.AssetStateTransition;

@Repository
public interface AssetStateTransitionRepository extends BaseRepository<AssetStateTransition, String> {

	List<AssetStateTransition> findByFromStateId(String fromStateId);

	List<AssetStateTransition> findByFromStateIdAndIsActive(String fromStateId, Boolean isActive);

	List<AssetStateTransition> findByIsActive(Boolean isActive);

	List<AssetStateTransition> findByToStateId(String toStateId);

}
