package com.inspoworks.ats.api.masters.repository;

import java.util.List;

import org.springframework.stereotype.Repository;

import com.inspoworks.ats.api.base.repository.BaseRepository;
import com.inspoworks.ats.api.masters.model.FormattedMessage;

@Repository
public interface FormattedMessageRepository extends BaseRepository<FormattedMessage, String>{


	public List<FormattedMessage> findByDeviceId(String deviceId);
	
	public List<FormattedMessage> findByVeteranId(String veteranId);


	
}
