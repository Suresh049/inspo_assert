package com.inspoworks.ats.api.security.repository;

import java.util.List;
import org.springframework.stereotype.Repository;
import com.inspoworks.ats.api.base.repository.BaseRepository;
import com.inspoworks.ats.api.security.model.SendMail;

@Repository
public interface EmailRepository extends BaseRepository<SendMail, String>{
	List<SendMail> findByStatus(String status);
}
