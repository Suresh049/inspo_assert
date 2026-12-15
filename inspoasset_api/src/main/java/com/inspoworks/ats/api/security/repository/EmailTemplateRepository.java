package com.inspoworks.ats.api.security.repository;

import org.springframework.stereotype.Repository; 
import com.inspoworks.ats.api.base.repository.BaseRepository;
import com.inspoworks.ats.api.security.model.EmailTemplate;

@Repository
public interface EmailTemplateRepository extends BaseRepository<EmailTemplate, String>{

}
