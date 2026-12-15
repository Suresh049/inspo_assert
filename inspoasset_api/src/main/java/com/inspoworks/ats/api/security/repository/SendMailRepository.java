package com.inspoworks.ats.api.security.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.inspoworks.ats.api.base.constant.Constants;
import com.inspoworks.ats.api.base.repository.BaseRepository;
import com.inspoworks.ats.api.security.model.SendMail;

@Repository
public interface SendMailRepository  extends BaseRepository<SendMail, String>{

	public Optional<List<SendMail>> findByStatus(@Param(Constants.STATUS) String status);
}
