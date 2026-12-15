package com.inspoworks.ats.api.security.repository;

import java.util.Optional;

import org.springframework.stereotype.Repository;

import com.inspoworks.ats.api.base.repository.BaseRepository;
import com.inspoworks.ats.api.security.model.UserAuth;



@Repository
public interface UserAuthRepository extends  BaseRepository<UserAuth, String> {
	
	public Optional<UserAuth> findByEmailId(String emailId);
	
	public Optional<UserAuth> findFirstByEmailId(String emailId);
	
	public UserAuth findByUserId(String userId);
		
	public void deleteByUserId(String userId);

//	@Modifying
//	@Query("UPDATE tbl_user_auth au SET au.password = :newpassword WHERE au.emailId = :email")
//	public void updateUserPassword(@Param("email") String emailId,@Param("newpassword") String update);
//	
//	@Modifying
//	@Query("UPDATE tbl_user_auth au SET au.credentialsExpired = false WHERE au.emailId = :email")
//	public void updateCredentials(String emailId);
//
//	@Modifying
//	@Query(value = "UPDATE tbl_user_auth au SET  au.password = :password , au.passwordExpiryDate = :expiryDate , au.credentialsExpired = :credentials WHERE au.emailId = :email" ,
//	nativeQuery = true)
//	public void updatePasswordAndPasswordExpiryDateAndCredentailsNonExpired(@Param("email") String emailId , @Param("password") String password, @Param("expiryDate") Date passwordExpiryDate,
//    @Param("credentials")	boolean b);
//
//	@Modifying
//	@Query(value = "UPDATE tbl_user_auth au SET  au.password = :password , au.passwordExpiryDate = :expiryDate , au.credentialsExpired = :credentails , au.authEnabled = :authEnabled WHERE au.emailId = :email" ,
//	nativeQuery = true)
//	public void updatePasswordAndPasswordExpiryDateAndCredentailsNonExpiredAndAuthEnabled(@Param("email") String emailId,@Param("password") String password,
//	@Param("expiryDate") Date passwordExpiryDate,@Param("credentials") boolean b,@Param("authEnabled") boolean c);
//
//	@Modifying
//	@Query("UPDATE tbl_user_auth au SET au.password = :newpassword WHERE au.emailId = :email")
//	public UserAuth updatePassCodeAndPassword(String passcode, String passcode2);
	
	
}
