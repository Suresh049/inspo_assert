package com.inspoworks.ats.api.security.repository;

import org.springframework.stereotype.Repository;

import com.inspoworks.ats.api.base.repository.BaseRepository;
import com.inspoworks.ats.api.security.model.NewLocationToken;
import com.inspoworks.ats.api.security.model.UserLocation;

@Repository
public interface NewLocationTokenRepository extends BaseRepository<NewLocationToken, Long> {

    NewLocationToken findByToken(String token);

    NewLocationToken findByUserLocation(UserLocation userLocation);

}
