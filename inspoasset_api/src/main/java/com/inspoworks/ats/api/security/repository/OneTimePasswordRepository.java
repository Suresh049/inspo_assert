package com.inspoworks.ats.api.security.repository;

import org.springframework.stereotype.Repository;

import com.inspoworks.ats.api.base.repository.BaseRepository;
import com.inspoworks.ats.api.security.model.OneTimePassword;

@Repository
public interface OneTimePasswordRepository extends BaseRepository<OneTimePassword, Long> {

	OneTimePassword findByOtp(String otp);

	OneTimePassword findByUserId(String userId);

	OneTimePassword findByEmailId(String emailId);


}
