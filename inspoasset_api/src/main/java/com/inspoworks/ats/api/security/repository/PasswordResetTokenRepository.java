package com.inspoworks.ats.api.security.repository;

import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import com.inspoworks.ats.api.base.repository.BaseRepository;
import com.inspoworks.ats.api.security.model.PasswordResetToken;
import com.inspoworks.ats.api.security.model.UserAuth;

import java.util.Optional;
import org.springframework.transaction.annotation.Transactional;

@Repository
public interface PasswordResetTokenRepository extends BaseRepository<PasswordResetToken, Long> {

    PasswordResetToken findByToken(String token); 
 
//    Stream<PasswordResetToken> findAllByExpiryDateLessThan(Date now);

    Optional<PasswordResetToken> findByUserAuth(UserAuth userAuth);

}
