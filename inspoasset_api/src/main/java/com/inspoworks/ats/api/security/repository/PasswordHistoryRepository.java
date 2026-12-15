package com.inspoworks.ats.api.security.repository;

import org.springframework.stereotype.Repository;

import com.inspoworks.ats.api.base.repository.BaseRepository;
import com.inspoworks.ats.api.security.model.PasswordHistoryModel;
import java.util.List;

@Repository
public interface PasswordHistoryRepository extends BaseRepository<PasswordHistoryModel, String>{

	// PasswordHistoryModel findByUserId(String userId);
	 List<PasswordHistoryModel> findByUserId(String userId);

}
