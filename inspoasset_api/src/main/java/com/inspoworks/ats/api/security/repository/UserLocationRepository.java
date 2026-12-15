package com.inspoworks.ats.api.security.repository;

import org.springframework.stereotype.Repository;

import com.inspoworks.ats.api.base.repository.BaseRepository;
import com.inspoworks.ats.api.security.model.User;
import com.inspoworks.ats.api.security.model.UserLocation;

@Repository
public interface UserLocationRepository extends BaseRepository<UserLocation, Long> {
    UserLocation findByCountryAndUser(String country, User user);

}
