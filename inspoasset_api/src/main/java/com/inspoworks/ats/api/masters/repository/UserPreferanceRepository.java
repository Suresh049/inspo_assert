package com.inspoworks.ats.api.masters.repository;

import org.springframework.stereotype.Repository;

import com.inspoworks.ats.api.base.repository.BaseRepository;
import com.inspoworks.ats.api.masters.model.UserPreference;


@Repository
public interface UserPreferanceRepository extends BaseRepository<UserPreference, String>{

	UserPreference findByUserId(String userId);

}
