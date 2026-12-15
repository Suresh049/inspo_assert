package com.inspoworks.ats.api.security.service;

import java.util.Optional;
import java.util.Base64;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import com.inspoworks.ats.api.base.constant.StringIteration;
import com.inspoworks.ats.api.base.model.Result;
import com.inspoworks.ats.api.security.model.ChangePassword;
import com.inspoworks.ats.api.security.model.LoginData;
import com.inspoworks.ats.api.security.model.LoginResponse;
import com.inspoworks.ats.api.security.model.ResetPasswordModel;
import com.inspoworks.ats.api.security.model.User;
import com.inspoworks.ats.api.security.model.UserAuth;
import com.inspoworks.ats.api.security.repository.UserAuthRepository;
import com.inspoworks.ats.api.security.repository.UserRepository;

@Service
public class SecurityService {

	private Logger logger = LogManager.getLogger(SecurityService.class);
	@Autowired(required = true)
	private UserAuthRepository userAuthRepository;

	@Autowired(required = true)
	private UserService userService;

	@Autowired(required = true)
	private UserRepository userRepository;

	@Autowired
	private PasswordEncoder passwordEncoder;

	
	
	/**
	 * 
	 * 
	 * @param data
	 * @return
	 */
	public LoginResponse doLogin(LoginData data) {
		try {
			if (data != null) {
				Optional<UserAuth> a = userAuthRepository.findByEmailId(data.getUserName());

				if (a.isPresent()) {
					UserAuth auth = a.get();
					String username = ("WEB".equals(data.getChennal())) ? auth.getEmailId() : null;
					
					if (auth.getPassword() != null && username != null && username.equals(data.getUserName())
							&& passwordEncoder.matches(data.getPassword(), auth.getPassword())) {
						return userService.findUserById(auth.getUserId());
					}
				}
				
				
				
				
				
				
				
				
			}
		} catch (Exception e) {
			logger.error(StringIteration.SPACE, e);
		}
		return null;
	}

	/**
	 * 
	 * 
	 * @param changePassword
	 * @return
	 */
	public boolean doPasswordChange(String channel, ChangePassword changePassword) {
		try {
			Optional<UserAuth> a = userAuthRepository.findByEmailId(changePassword.getEmailId());
			
			if(a.isPresent()) {
			UserAuth auth = a.get();
						
			User u = userService.findById(auth.getUserId());
			if ("WEB".equals(channel)) {
				if (passwordEncoder.matches(changePassword.getOldPassword(), auth.getPassword())) {
					Optional<UserAuth> users = userAuthRepository.findByEmailId(changePassword.getEmailId());
					
					if(users.isPresent()) {
						UserAuth ua = users.get();
						ua.setPassword(passwordEncoder.encode(changePassword.getNewPassword()));
						userAuthRepository.save(ua);
					}

					User user  =  userRepository.findByEmail(channel);
					
					if(user != null) {
						user.setNewUserValidateWeb(false);
						userRepository.save(user);
					}

					return true;
				}
			} else {
				if (auth.getPasscode().equals(changePassword.getOldPassword())) {
					auth.setPasscode(changePassword.getNewPassword());
					userAuthRepository.save(auth);
					u.setNewUserValidateMobile(false);
					userRepository.save(u);
					return true;
				}
			}

		} }catch (Exception e) {
			logger.error(StringIteration.SPACE, e);
		}
		return false;
	}

	
	
	
	
	
	
	/**
	 * 
	 * Verify user activation token before setting up the password from the user.
	 * 
	 * @param token
	 * @return
	 */
	public Result<?> verifyUserActivationToken(String token) {
		Result<?> result = new Result<>();
		try {
			 new String(Base64.getDecoder().decode(token.getBytes()));

		} catch (Exception e) {
			result.setCode(StringIteration.ERROR_CODE1);
			result.setMessage(e.getMessage());
		}
		return result;
	}
	
	
	
	
	
	
	/**
	 * 
	 * 
	 * @param passwordModel
	 * @return
	 */
	public Result<?> createNewPassword(ResetPasswordModel passwordModel) {
		Result<?> result = new Result<>();
		try {
		 new String(Base64.getDecoder().decode(passwordModel.getToken().getBytes()));
		
		} catch (Exception e) {
			result.setCode(StringIteration.ERROR_CODE1);
			result.setMessage(e.getMessage());
		}
		return result;
	}
	
	
	
	
	

	public boolean doResetPassword() {
	
		return false;
	}

	
	

}
