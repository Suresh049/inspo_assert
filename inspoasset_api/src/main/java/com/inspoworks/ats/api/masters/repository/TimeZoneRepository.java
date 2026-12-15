package com.inspoworks.ats.api.masters.repository;

import java.util.List;

import org.springframework.stereotype.Repository;

import com.inspoworks.ats.api.base.repository.BaseRepository;
import com.inspoworks.ats.api.masters.model.TimeZone; 

@Repository
public interface TimeZoneRepository extends BaseRepository<TimeZone, String> {
	
	List<TimeZone> findByTimeZoneName(String timeZoneName);

	List<TimeZone> findByTimeZoneNameAndTimeZoneCode(String timeZoneName, String timeZoneCode);

}
