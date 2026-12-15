package com.inspoworks.ats.api.security.repository;

import java.util.Date;
import java.util.stream.Stream;

import com.inspoworks.ats.api.base.repository.BaseRepository;
import com.inspoworks.ats.api.security.model.User;
import com.inspoworks.ats.api.security.model.UserAuth;
import com.inspoworks.ats.api.security.model.VerificationToken;
import java.util.List;
import java.util.Optional;
public interface VerificationTokenRepository extends BaseRepository<VerificationToken, String> {

    // VerificationToken findByToken(String token);
    Optional<VerificationToken> findFirstByToken(String token);

    VerificationToken findByUser(User user);

    Stream<VerificationToken> findAllByExpiryDateLessThan(Date now);

    List<VerificationToken> findAllByToken(String token);

    void deleteByUser(UserAuth user);
}
