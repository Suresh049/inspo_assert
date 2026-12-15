package com.inspoworks.ats.api.security.repository;

 
import java.util.Optional;

import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import com.inspoworks.ats.api.base.repository.BaseRepository;
import com.inspoworks.ats.api.security.model.MobilePin; 

@Repository
public interface MobilePinRepository extends BaseRepository<MobilePin, Long>  { 
	
	public MobilePin findByPin(String pin);
	
	@Query(value= "select * from tbl_mobile_pin where user_id=:userId  ", nativeQuery=true)
	public Optional<MobilePin> findByUserId(String userId);

	@Query(value= "select * from tbl_mobile_pin where user_id=:userId ", nativeQuery=true)
	public MobilePin updatePin( String userId);
}
