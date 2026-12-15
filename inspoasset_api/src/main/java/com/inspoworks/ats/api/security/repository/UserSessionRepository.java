package com.inspoworks.ats.api.security.repository;

import java.util.List;

import org.springframework.stereotype.Repository;

import com.inspoworks.ats.api.base.repository.BaseRepository;
import com.inspoworks.ats.api.security.model.UserSession;




@Repository
public interface UserSessionRepository extends  BaseRepository<UserSession, String> {
	

	public List<UserSession> findByUserId(String userId);
	
	
	public List<UserSession> findByUserIdAndStatus(String userId, String status);


	public UserSession findBySessionId(String sessionId);

	
	
}
