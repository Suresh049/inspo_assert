package com.inspoworks.ats.api.security.service;

import java.io.StringWriter;
import java.io.UnsupportedEncodingException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.Date;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.sql.Timestamp;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.apache.velocity.VelocityContext;
import org.apache.velocity.app.Velocity;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Example;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.security.authentication.CredentialsExpiredException;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import com.inspoworks.ats.api.base.constant.Constants;
import com.inspoworks.ats.api.base.constant.StringIteration;
import com.inspoworks.ats.api.base.exception.PasswordExpiredException;
import com.inspoworks.ats.api.base.model.Result;
import com.inspoworks.ats.api.base.service.BaseService;
import com.inspoworks.ats.api.base.util.CommonUtil;
import com.inspoworks.ats.api.base.util.ConfigUtil;
import com.inspoworks.ats.api.dto.PageRequestData;
import com.inspoworks.ats.api.masters.dto.UserDto;
import com.inspoworks.ats.api.masters.model.UserPreference;
import com.inspoworks.ats.api.masters.repository.UserPreferanceRepository;
import com.inspoworks.ats.api.security.model.EmailTemplate;
import com.inspoworks.ats.api.security.model.LoginResponse;
import com.inspoworks.ats.api.security.model.MyProfile;
import com.inspoworks.ats.api.security.model.NewLocationToken;
import com.inspoworks.ats.api.security.model.PasswordDetails;
import com.inspoworks.ats.api.security.model.PasswordHistoryModel;
import com.inspoworks.ats.api.security.model.PasswordResetToken;
import com.inspoworks.ats.api.security.model.Role;
import com.inspoworks.ats.api.security.model.SendMail;
import com.inspoworks.ats.api.security.model.User;
import com.inspoworks.ats.api.security.model.UserAuth;
import com.inspoworks.ats.api.security.model.VerificationToken;
import com.inspoworks.ats.api.security.repository.EmailRepository;
import com.inspoworks.ats.api.security.repository.PasswordHistoryRepository;
import com.inspoworks.ats.api.security.repository.PasswordResetTokenRepository;
import com.inspoworks.ats.api.security.repository.RoleRepository;
import com.inspoworks.ats.api.security.repository.UserAuthRepository;
import com.inspoworks.ats.api.security.repository.UserRepository;
import com.inspoworks.ats.api.security.repository.VerificationTokenRepository;
import com.inspoworks.ats.api.security.util.SecurityUtil;

@Service
public class UserService implements BaseService<User, String>, UserDetailsService, IUserService, ISecurityUserService {

	private Logger logger = LogManager.getLogger(UserService.class);

	private final UserRepository userRepository;
	private final VerificationTokenRepository verificationTokenRepository;
	private final UserPreferanceRepository userPreferanceRepository;
	private final UserAuthRepository userAuthRepository;
	private final EmailRepository emailRepo;
	private final PasswordHistoryRepository passwordHistoryRepository;
	private final RoleRepository roleRepository;
	private final EmailTemplateService emailTemplateService;
	private final PasswordEncoder passwordEncoder;

	public static final String TOKEN_INVALID = "invalidToken";
	public static final String TOKEN_EXPIRED = "expired";
	public static final String TOKEN_VALID = "valid";

	public static final String QR_PREFIX = "https://chart.googleapis.com/chart?chs=200x200&chld=M%%7C0&cht=qr&chl=";
	public static final String APP_NAME = "SpringRegistration";

	public UserService(UserRepository userRepository, VerificationTokenRepository verificationTokenRepository,
			UserPreferanceRepository userPreferanceRepository, UserAuthRepository userAuthRepository,
			EmailRepository emailRepo, PasswordHistoryRepository passwordHistoryRepository,
			RoleRepository roleRepository, EmailTemplateService emailTemplateService,
			UserPreferanceRepository preferanceRepository, PasswordResetTokenRepository passwordTokenRepository,
			PasswordEncoder passwordEncoder) {
		super();
		this.userRepository = userRepository;
		this.verificationTokenRepository = verificationTokenRepository;
		this.userPreferanceRepository = userPreferanceRepository;
		this.userAuthRepository = userAuthRepository;
		this.emailRepo = emailRepo;
		this.passwordHistoryRepository = passwordHistoryRepository;
		this.roleRepository = roleRepository;
		this.emailTemplateService = emailTemplateService;
		this.preferanceRepository = preferanceRepository;
		this.passwordTokenRepository = passwordTokenRepository;
		this.passwordEncoder = passwordEncoder;
	}

	@Override
	public List<User> findAll() {
		try {
			
				List<User> user = userRepository.findAll();
				if (!user.isEmpty()) {
					return user.stream().sorted(Comparator.comparing(User::getCreatedOn, Comparator.reverseOrder()))
							.collect(Collectors.toList());
				}
			
		} catch (Exception e) {
			logger.error(StringIteration.SPACE, e);
		}
		return new ArrayList<>();
	}

public List<User> findAllActiveUsers() {
    try {
        List<User> users = userRepository.findByStatusIgnoreCase("active");
        if (!users.isEmpty()) {
            return users.stream()
                    .sorted(Comparator.comparing(User::getCreatedOn, Comparator.reverseOrder()))
                    .collect(Collectors.toList());
        }
    } catch (Exception e) {
        logger.error(StringIteration.SPACE, e);
    }
    return new ArrayList<>();
}
	public List<User> findByRoleId(String roleId) {
		try {
			return userRepository.findByRoleId(roleId);
		} catch (Exception e) {
			logger.error(StringIteration.SPACE, e);
		}
		return new ArrayList<>();
	}

	public Long count() {
		try {
			return userRepository.count();
		} catch (Exception e) {
			logger.error(StringIteration.SPACE, e);
		}
		return null;

	}

	@Override
	public User findById(String userId) {
		try {

			Optional<User> option = userRepository.findByUserId(userId);
			if (option.isPresent()) {
				return option.get();
			}

		} catch (Exception e) {
			logger.error(StringIteration.SPACE, e);
		}
		return null;
	}

	public User getUserByUserId(String userId) {
		try {
			Optional<User> user = userRepository.findByUserId(userId);
			if (user.isPresent()) {
				return user.get();
			}

		} catch (Exception e) {
			logger.error(StringIteration.SPACE, e);
		}
		return null;
	}

	@Autowired
	UserPreferanceRepository preferanceRepository;

	public LoginResponse findUserById(String id) {
		try {
			Optional<User> optional = userRepository.findByUserId(id);
			if (optional.isPresent()) {
				User u = optional.get();
//				Query query = new Query();
//				query.addCriteria(Criteria.where(Constants.ROLEID).is(u.getRoleId()));
				Optional<Role> r = roleRepository.findByRoleId(u.getRoleId());
//				mongoOperations.findOne(query, Role.class);
				LoginResponse mapper = new LoginResponse();
				mapper.setRole(r.get());
				mapper.setUser(u);

				Optional<UserPreference> option = preferanceRepository.findById(u.getUserId());
				if (option.isPresent()) {
					mapper.setLanguage(option.get().getLanguage());
				} else {
					mapper.setLanguage(Constants.EN);
				}

				return mapper;
			}
		} catch (Exception e) {
			logger.error(StringIteration.SPACE, e);
		}
		return null;
	}

	// private Optional<User> verifyPhoneNo(String phoneNo) {
	// 	try {
	// 		return userRepository.findByPhoneNo(phoneNo);
	// 	} catch (Exception e) {
	// 		logger.error(StringIteration.SPACE, e);
	// 	}
	// 	return Optional.empty();
	// }

	private Optional<User> verifyPhoneNo(String phoneNo) {
    try {
        if (phoneNo == null || phoneNo.trim().isEmpty()) {
            return Optional.empty(); 
        }
        return userRepository.findByPhoneNo(phoneNo); 
    } catch (Exception e) {
        logger.error(StringIteration.SPACE, e);
    }
    return Optional.empty();
}

	@Override
	public Result<User> update(User t) {
		Result<User> result = new Result<>();
		try {
			if (t != null) {

				Optional<User> us = userRepository.findByUserId(t.getUserId());

				if (us.isPresent()) {
					User u = us.get();
					u.setRoleId(t.getRoleId());
					u.setFirstName(t.getFirstName());
					u.setLastName(t.getLastName());
					u.setPhoneNo(t.getPhoneNo());
					u.setStatus(t.getStatus());
					u.setImageUrl(t.getImageUrl());
					CommonUtil.setModifiedOn(u);
					

					Optional<Role> optionRole = roleRepository.findById(t.getRoleId());
					if (optionRole.isPresent()) {
						u.setRoleName(optionRole.get().getRoleName());
						u.setRoleId(t.getRoleId());
					}

					User usr = userRepository.save(u);
					result.setCode(StringIteration.SUCCESS_CODE);
					result.setMessage(Constants.SUCCESSFULLYUPDATED);
					result.setData(usr);
				}
			}
		} catch (Exception e) {
			result.setCode(StringIteration.ERROR_CODE1);
			result.setMessage(e.getLocalizedMessage());
			logger.error(StringIteration.SPACE, e);
		}
		return result;
	}

	public Result<User> updateUserProfileImage(User t) {
		Result<User> result = new Result<>();
		try {
			if (t != null) {
				Optional<User> us = userRepository.findByUserId(t.getUserId());
//				mongoOperations.findOne(new Query(Criteria.where(Constants.USERID).is(t.getUserId())),
//				User.class);
				if (us.isPresent()) {
					User u = us.get();
					u.setImageUrl(t.getImageUrl());
					CommonUtil.setModifiedOn(u);
					User usr = userRepository.save(u);
					result.setCode(StringIteration.SUCCESS_CODE);
					result.setMessage(Constants.SUCCESSFULLYUPDATED);
					result.setData(usr);
				}
			}
		} catch (Exception e) {
			result.setCode(StringIteration.ERROR_CODE1);
			result.setMessage(e.getLocalizedMessage());
			logger.error(StringIteration.SPACE, e);
		}
		return result;
	}

	// @Override
	// public Result<User> delete(String userId) {
	// 	Result<User> result = new Result<>();
	// 	try {
			
	// 		userRepository.deleteById(userId);
	// 		UserAuth auth =userAuthRepository.findByUserId(userId);
	// 		if(auth != null) {
	// 			userAuthRepository.delete(auth);	
	// 		}
			
	// 		result.setCode(StringIteration.SUCCESS_CODE);
	// 		result.setMessage(StringIteration.SUCCESSFULLYDELETED);
	// 	} catch (Exception e) {
	// 		result.setCode(StringIteration.ERROR_CODE1);
	// 		result.setMessage(e.getLocalizedMessage());
	// 		logger.error(StringIteration.SPACE, e);
	// 	}
	// 	return result;
	// }
@Override
public Result<User> delete(String userId) {
    Result<User> result = new Result<>();
    try {
        result.setCode(StringIteration.ERROR_CODE1);
        result.setMessage("Unable to delete user. Please contact the support team.");
        logger.error(StringIteration.SPACE);
    } catch (Exception e) {
        result.setCode(StringIteration.ERROR_CODE1);
        result.setMessage("Unable to delete user. Please contact the support team.");
        logger.error(StringIteration.SPACE, e);
    }
    return result;
}
	public Optional<User> checkUserByEmail(String email) {
		try {
			return userRepository.email(email);
		} catch (Exception e) {
			logger.error(StringIteration.SPACE, e);
		}
		return Optional.empty();
	}

	public Optional<UserAuth> checkUserAuthByEmail(String email) {
		try {
			return userAuthRepository.findByEmailId(email);
		} catch (Exception e) {
			logger.error(StringIteration.SPACE, e);
		}
		return Optional.empty();
	}

	@Autowired
	private PasswordResetTokenRepository passwordTokenRepository;

	// public String createPasswordResetTokenForUser(final UserAuth user, final String token) {

	// 	PasswordResetToken p = new PasswordResetToken();
	// 	UserAuth us = new UserAuth();
	// 	us.setEmailId(user.getEmailId());
	// 	us.setAuthEnabled(true);
	// 	p.setUserAuth(us);

	// 	List<PasswordResetToken> op = passwordTokenRepository.findAll(Example.of(p));

	// 	for (PasswordResetToken passwordResetToken : op) {
	// 		passwordTokenRepository.delete(passwordResetToken);
	// 	}

	// 	final PasswordResetToken myToken = new PasswordResetToken(token, user);

	// 	passwordTokenRepository.save(myToken);

	// 	Optional<User> u = userRepository.findById(user.getUserId());
	// 	if (u.isPresent()) {

	// 		Optional<UserPreference> upOption = userPreferanceRepository.findById(user.getUserId());
	// 		String language = Constants.EN;
	// 		if (upOption.isPresent()) {
	// 			language = upOption.get().getLanguage();
	// 		}
	// 		constructResetTokenEmail(token, u.get(), language);

	// 	}
	// 	return token;
	// }

public String createPasswordResetTokenForUser(final UserAuth user, final String token) {

    
    passwordTokenRepository.findByUserAuth(user).ifPresent(existing -> {
        passwordTokenRepository.delete(existing);
        passwordTokenRepository.flush(); 
    });

 
    final PasswordResetToken myToken = new PasswordResetToken(token, user);
    passwordTokenRepository.save(myToken);

    Optional<User> u = userRepository.findById(user.getUserId());
    if (u.isPresent()) {
        Optional<UserPreference> upOption = userPreferanceRepository.findById(user.getUserId());
        String language = Constants.EN;
        if (upOption.isPresent()) {
            language = upOption.get().getLanguage();
        }
        constructResetTokenEmail(token, u.get(), language);
    }

    return token;
}
	private void constructResetTokenEmail(final String token, final User user, final String language) {

		EmailTemplate emailTemplate = emailTemplateService.findById("RESET_PASSWORD");
		SendMail mail = new SendMail();
		mail.setFrom(ConfigUtil.getFromEmail());
		mail.setSubject("Welldercare - Password Reset");
		String[] s = { user.getEmail() };
		mail.setTo(s);
		mail.setToName(user.getFirstName());
		mail.setStatus(Constants.PENDING);
		mail.setId(System.currentTimeMillis() + "");
		VelocityContext context = new VelocityContext();
		context.put("user", user);
		context.put("token", token);
		context.put("name", user.getFirstName() + " " + user.getLastName());
		context.put("origin", ConfigUtil.getAppLink());
		context.put("language", language);

		StringWriter writer = new StringWriter();
		String templateStr = emailTemplate.getMailTemplate();
		Velocity.evaluate(context, writer, Constants.LOGTAGNAME, templateStr);
		mail.setMessage(writer.toString());

		emailRepo.save(mail);
	}

	public void constructResendVerificationTokenEmail(final String token, final UserAuth user, final String language) {
		EmailTemplate emailTemplate = emailTemplateService.findById("WELCOME");
		if (emailTemplate == null) {
			logger.error("WELLCOME is empty");
		}
		User u = userRepository.findByEmail(user.getEmailId());
		if (u != null && emailTemplate != null) {

			logger.error(u.getEmail());

			SendMail mail = new SendMail();
			mail.setFrom(ConfigUtil.getFromEmail());
			mail.setSubject(emailTemplate.getSubject());
			String[] s = { u.getEmail() };
			mail.setTo(s);
			mail.setToName(u.getFirstName());
			mail.setStatus(Constants.PENDING);
			mail.setId(CommonUtil.getID());
			VelocityContext context = new VelocityContext();
			context.put("userId", u.getEmail());
			context.put("token", token);
			context.put("origin", ConfigUtil.getAppLink());
			context.put("language", language);
			context.put(StringIteration.FULLNAME, u.getFirstName() + StringIteration.SPACE + u.getLastName());
			Optional<Role> roles = roleRepository.findByRoleId(u.getRoleId());

			if (roles.isPresent()) {
				context.put("role", roles.get().getDescription());
			}
			context.put("email", u.getEmail());
			context.put("phoneNo", u.getPhoneNo());
			StringWriter swOut = new StringWriter();
			String templateStr = emailTemplate.getMailTemplate();
			Velocity.evaluate(context, swOut, Constants.LOGTAGNAME, templateStr);
			mail.setMessage(swOut.toString());

			SendMail n = emailRepo.save(mail);

			logger.info(Constants.DONE);
			System.err.println("Email is here" + n.getMessage());

		}

	}

	/**
	 * 
	 * 
	 * 
	 */
// 	@Override
// 	public UserDetails loadUserByUsername(String email) throws UsernameNotFoundException, PasswordExpiredException {

// 		boolean accountNonExpired = true;
// 		boolean credentialsNonExpired = true;
// 		boolean accountNonLocked = true;
// 		boolean userActive = false;

// 		try {
// //			System.err.println("auth is here  "+email);
// 			Optional<UserAuth> auth = userAuthRepository.findByEmailId(email);
// 			System.err.println("auth   " + auth.isPresent());
// 			if (!auth.isPresent()) {
// 				throw new UsernameNotFoundException(email + StringIteration.NOTFOUND);
// 			}
// 			UserAuth a = auth.get();
// 			System.err.println("user " + a);

// 			Optional<User> user = userRepository.findById(a.getUserId());

// 			if (user.isPresent()) {
// 				Optional<Role> role = roleRepository.findById(user.get().getRoleId());
// 				if (role.isPresent()) {
// 					User a1 = user.get();
// 					Integer date = CommonUtil.dateDifferance(a.getPasswordExpiryDate());
// 					if (a1.getStatus().equalsIgnoreCase(Constants.ACTIVE)) {
// 						userActive = true;
// 					}

// 					if (!a.isCredentialsNonExpired()) {
// 						throw new PasswordExpiredException(StringIteration.PASSWORDEXPIRED);
// 					}

// 					if (date <= 0) {
// 						a.setCredentialsNonExpired(false);
// //						Update update = new Update();
// //						update.set(Constants.CREDENTIALSNONEXPIRED, false);

// 						Optional<UserAuth> userAuth = userAuthRepository.findByEmailId(a.getEmailId());

// 						if (userAuth.isPresent()) {
// 							UserAuth userauth = userAuth.get();
// 							userauth.setCredentialsNonExpired(false);
// 							userAuthRepository.save(userauth);
// 						}

// //						userAuthRepository.updateCredentials(a.getEmailId());
// //						mongoOperations.findAndModify(new Query(Criteria.where(Constants.EMAILID).is(a.getEmailId())),
// //						update, UserAuth.class);
// 						logger.info(StringIteration.TODAYYOURPASSWORDEXPIRED);
// 					}

// 					if (date < 5) {
// 						logger.info(StringIteration.PASSWORDISEXPIREDON, date, StringIteration.DAYS);
// 					}
// 					logger.info(StringIteration.SETCREDENTIALNONEXPIRED, a.isCredentialsNonExpired());
// 					return new org.springframework.security.core.userdetails.User(a.getEmailId(), a.getPassword(),
// 							userActive, accountNonExpired, credentialsNonExpired, accountNonLocked,
// 							Arrays.asList(new SimpleGrantedAuthority(role.get().getRoleName())));
// 				}
// 			}

// 		} catch (CredentialsExpiredException e) {
// 			logger.info(e.getMessage());

// 		}
// 		return null;

// 	}
@Override
public UserDetails loadUserByUsername(String email) throws UsernameNotFoundException, PasswordExpiredException {

    boolean accountNonExpired = true;
    boolean credentialsNonExpired = true;
    boolean accountNonLocked = true;
    boolean userActive = false;

    try {
        Optional<UserAuth> auth = userAuthRepository.findByEmailId(email);
        System.err.println("auth   " + auth.isPresent());

        if (!auth.isPresent()) {
            throw new UsernameNotFoundException(email + StringIteration.NOTFOUND);
        }

        UserAuth a = auth.get();
        System.err.println("user " + a);

        Optional<User> user = userRepository.findById(a.getUserId());

        if (user.isPresent()) {
            Optional<Role> role = roleRepository.findById(user.get().getRoleId());

            if (role.isPresent()) {
                User a1 = user.get();
                // Integer date = CommonUtil.dateDifferance(a.getPasswordExpiryDate());
	Integer date;
if (a.getPasswordExpiryDate() != null) {
    date = CommonUtil.dateDifferance(a.getPasswordExpiryDate());
} else {
    date = Integer.MAX_VALUE; 
}
                if (a1.getStatus().equalsIgnoreCase(Constants.ACTIVE)) {
                    userActive = true;
                }

                if (!a.isCredentialsNonExpired()) {
                    throw new PasswordExpiredException(StringIteration.PASSWORDEXPIRED);
                }

                if (date <= 0) {
                    a.setCredentialsNonExpired(false);
                    Optional<UserAuth> userAuth = userAuthRepository.findByEmailId(a.getEmailId());
                    if (userAuth.isPresent()) {
                        UserAuth userauth = userAuth.get();
                        userauth.setCredentialsNonExpired(false);
                        userAuthRepository.save(userauth);
                    }
                    logger.info(StringIteration.TODAYYOURPASSWORDEXPIRED);
                }

                if (date < 5) {
                    logger.info(StringIteration.PASSWORDISEXPIREDON, date, StringIteration.DAYS);
                }

                String roleName = role.get().getRoleName();
                System.err.println("roleName: " + roleName); 

                if (roleName == null || roleName.isBlank()) {
                    roleName = "ROLE_USER";
                    logger.warn("Role name is null/empty for user: {}. Defaulting to ROLE_USER", email);
                }
                if (!roleName.startsWith("ROLE_")) {
                    roleName = "ROLE_" + roleName;
                }

                logger.info(StringIteration.SETCREDENTIALNONEXPIRED, a.isCredentialsNonExpired());

                return new org.springframework.security.core.userdetails.User(
                        a.getEmailId(),
                        a.getPassword(),
                        userActive,
                        accountNonExpired,
                        credentialsNonExpired,
                        accountNonLocked,
                        Arrays.asList(new SimpleGrantedAuthority(roleName)) 
                );

            } else {
                logger.error("No role found for roleId: {} of user: {}", user.get().getRoleId(), email);
                throw new UsernameNotFoundException("Role not found for user: " + email);
            }

        } else {
            logger.error("No user record found for userId: {} with email: {}", a.getUserId(), email);
            throw new UsernameNotFoundException("User record not found for: " + email);
        }

    } catch (CredentialsExpiredException e) {
        logger.info(e.getMessage());
    }

    return null;
}
	

@Override
	public UserAuth getUser(String verificationToken) {
		return null;
	}

	// @Override
	// public void createVerificationTokenForUser(UserAuth user, String token) {
	// 	VerificationToken token2 = new VerificationToken(token, user);
	// 	token2.setVerificationId(ConfigUtil.generatePrimaryKey());
	// 	token2.setStatus(Constants.INACTIVE);
	// 	System.err.println("verification token" + token2);
	// 	verificationTokenRepository.save(token2);
	// }

public void createVerificationTokenForUser(UserAuth user, String token) {
 verificationTokenRepository.deleteByUser(user);  
    
    VerificationToken myToken = new VerificationToken(token, user);
    myToken.setVerificationId(CommonUtil.getID());
	myToken.setStatus(Constants.INACTIVE); 
    verificationTokenRepository.save(myToken);
}
	// @Override
	// public VerificationToken getVerificationToken(String verificationToken) {
	// 	return verificationTokenRepository.findByToken(verificationToken);
	// }
// @Override	
// public VerificationToken getVerificationToken(String token) {
//     List<VerificationToken> tokens = verificationTokenRepository.findAllByToken(token);
//     if (tokens == null || tokens.isEmpty()) {
//         return null;
//     }
//     return tokens.get(tokens.size() - 1);
// }
public VerificationToken getVerificationToken(String token) {
    return verificationTokenRepository.findFirstByToken(token).orElse(null);
}
	@Override
	public VerificationToken generateNewVerificationToken(String existingVerificationToken) {
		VerificationToken vToken = verificationTokenRepository.findFirstByToken(existingVerificationToken).orElse(null);

		if (vToken != null) {
			vToken.updateToken(UUID.randomUUID().toString());
			return verificationTokenRepository.save(vToken);

		}
		return vToken;
	}

	@Override
	public UserAuth findUserByEmail(String email) {
		Optional<UserAuth> option = userAuthRepository.findByEmailId(email);
		if (option.isPresent()) {
			return option.get();
		}
		return null;
	}

	@Override
	public PasswordResetToken getPasswordResetToken(String token) {
		return null;
	}

	@Override
	public Optional<UserAuth> getUserByPasswordResetToken(String token) {
		return Optional.ofNullable(passwordTokenRepository.findByToken(token).getUserAuth());
	}

	@Override
	public Optional<User> getUserByID(String id) {
		return userRepository.findById(id);
	}

	@Override
	public Result<String> changeUserPassword(UserAuth user, String password) {
		Result<String> result = new Result<>();

		boolean isPasswordInTheHistory = checkPasswordFromPasswordHistory(user.getUserId(), password);
		if (isPasswordInTheHistory) {
			result.setCode(StringIteration.ERROR_CODE4);
			result.setMessage(StringIteration.YOURNEWPASSWORDALREADYUSEDINTHEPASSWORDHISTORY);
			return result;
		}

		String encoded = passwordEncoder.encode(password);
		Optional<UserAuth> userAuth = userAuthRepository.findByEmailId(user.getEmailId());

		if (userAuth.isPresent()) {
			UserAuth ua = userAuth.get();
			ua.setPassword(encoded);
			ua.setPasswordExpiryDate(CommonUtil.getPasswordExpiryDate());
			ua.setCredentialsNonExpired(true);
			userAuthRepository.save(ua);
		}

//		userAuthRepository.updatePasswordAndPasswordExpiryDateAndCredentailsNonExpired
//		(user.getEmailId() ,new String(p) , CommonUtil.getPasswordExpiryDate() , true);
//		mongoOperations.findAndModify(new Query(Criteria.where(Constants.EMAILID).is(user.getEmailId())), update,
//		UserAuth.class);

		updatePasswordHistory(user.getUserId(), encoded);

		result.setCode(StringIteration.SUCCESS_CODE);
		result.setMessage(Constants.SUCCESS);
		return result;

	}

	/**
	 * 
	 * 
	 * @param user
	 * @param password
	 * @return
	 */
	// public Result<String> createUserPassword(UserAuth user, String password) {
	// 	Result<String> result = new Result<>();
	// 	boolean isPasswordInTheHistory = checkPasswordFromPasswordHistory(user.getUserId(), password);
	// 	System.err.println("exist pass " + isPasswordInTheHistory);
	// 	if (isPasswordInTheHistory) {
	// 		result.setCode(StringIteration.ERROR_CODE4);
	// 		result.setMessage(StringIteration.YOURNEWPASSWORDALREADYUSEDINTHEPASSWORDHISTORY);
	// 		return result;
	// 	}

	// 	String psWord = passwordEncoder.encode(password);
	// 	// Optional<UserAuth> n = userAuthRepository.findByEmailId(user.getEmailId());
	// 	      System.err.println(">>> Looking up UserAuth by email: " + user.getEmailId());
    //           Optional<UserAuth> n = userAuthRepository.findFirstByEmailId(user.getEmailId());
	// 		   System.err.println(">>> UserAuth found: " + n.isPresent());

	// 	if (n.isPresent()) {
	// 		UserAuth userAuth = n.get();
	// 		userAuth.setPassword(psWord);
	// 		userAuth.setAuthEnabled(true);
	// 		userAuth.setCredentialsNonExpired(true);
	// 		userAuth.setPasswordExpiryDate(CommonUtil.getPasswordExpiryDate());
	// 		userAuthRepository.save(userAuth);
	// 	}
    //     System.err.println(">>> Looking up User by email: " + user.getEmailId());
	// 	User currentUser = userRepository.findFirstByEmail(user.getEmailId());

	// 	if (currentUser != null) {
	// 		currentUser.setNewUserValidateWeb(false);
	// 		currentUser.setStatus(Constants.ACTIVE);
	// 		userRepository.save(currentUser);
	// 	}

	// 	updatePasswordHistory(user.getUserId(), psWord);
	// 	result.setCode(StringIteration.SUCCESS_CODE);
	// 	return result;
	//}


public Result<String> createUserPassword(UserAuth user, String password) {
    Result<String> result = new Result<>();

    System.err.println(">>> CUP STEP 1: checkPasswordHistory for userId=" + user.getUserId());
    boolean isPasswordInTheHistory = checkPasswordFromPasswordHistory(user.getUserId(), password);

    if (isPasswordInTheHistory) {
        result.setCode(StringIteration.ERROR_CODE4);
        result.setMessage(StringIteration.YOURNEWPASSWORDALREADYUSEDINTHEPASSWORDHISTORY);
        return result;
    }

    String psWord = passwordEncoder.encode(password);

    System.err.println(">>> CUP STEP 2: findFirstByEmailId for email=" + user.getEmailId());
    Optional<UserAuth> n = userAuthRepository.findFirstByEmailId(user.getEmailId()); // MUST be findFirst

    if (n.isPresent()) {
        UserAuth userAuth = n.get();
        userAuth.setPassword(psWord);
        userAuth.setAuthEnabled(true);
        userAuth.setCredentialsNonExpired(true);
        userAuth.setPasswordExpiryDate(CommonUtil.getPasswordExpiryDate());
        userAuthRepository.save(userAuth);
    }

    System.err.println(">>> CUP STEP 3: findFirstByEmail for email=" + user.getEmailId());
    User currentUser = userRepository.findFirstByEmail(user.getEmailId()); // MUST be findFirst

    if (currentUser != null) {
        currentUser.setNewUserValidateWeb(false);
        currentUser.setStatus(Constants.ACTIVE);
        userRepository.save(currentUser);
    }

    System.err.println(">>> CUP STEP 4: updatePasswordHistory");
    updatePasswordHistory(user.getUserId(), psWord);

    result.setCode(StringIteration.SUCCESS_CODE);
    return result;
}
	


/**
	 * to update the password history
	 * 
	 * 
	 * @param userId
	 * @param password
	 */

	public void updatePasswordHistory(String userId, String password) {
		Optional<PasswordHistoryModel> option = passwordHistoryRepository.findById(userId);
		PasswordHistoryModel m = null;
		if (option.isPresent()) {
			m = option.get();
			System.err.println("password" + m);
			if (m.getPasswordDetail().size() == 3) {
				m.getPasswordDetail().remove(0);
			}
			m.getPasswordDetail().add(new PasswordDetails(new Date(), password));
		} else {
			ArrayList<PasswordDetails> list = new ArrayList<>();
			list.add(new PasswordDetails(new Date(), password));
			m = new PasswordHistoryModel(userId, list);
			m.setPasswordHistoryId(System.currentTimeMillis() + "");
		}
		passwordHistoryRepository.save(m);
	}

	/**
	 * If password matched in the password history then need not be allowed. If not,
	 * then allow
	 * 
	 * 
	 * 
	 */
	// public boolean checkPasswordFromPasswordHistory(String userId, String password) {
// 		PasswordHistoryModel passmodel = passwordHistoryRepository.findByUserId(userId);
// //		mongoOperations.findOne(new Query(Criteria.where(Constants.USERID).is(userId)),
// //				PasswordHistoryModel.class);
// 		if (passmodel != null && passmodel.getPasswordDetail() != null) {
// 			for (PasswordDetails p : passmodel.getPasswordDetail()) {
// 				if (passwordEncoder.matches(password, p.getPassword())) {
// 					return true;
// 				}
// 			}
// 		}
// 		return false;
// 	}

public boolean checkPasswordFromPasswordHistory(String userId, String password) {
    
    List<PasswordHistoryModel> passList = passwordHistoryRepository.findByUserId(userId);
    
    if (passList == null || passList.isEmpty()) {
        return false;
    }
    
    for (PasswordHistoryModel passmodel : passList) {
        if (passmodel.getPasswordDetail() != null) {
            for (PasswordDetails p : passmodel.getPasswordDetail()) {
                if (passwordEncoder.matches(password, p.getPassword())) {
                    return true;
                }
            }
        }
    }
    return false;
}
	@Override
	public boolean checkIfValidOldPassword(UserAuth user, String oldPassword) {

		if (user == null) {
			return false;
		}

		return passwordEncoder.matches(oldPassword, user.getPassword());
	}

	@Override
	public String validateVerificationToken(String token) {
		return null;
	}

	@Override
	public String generateQRUrl(User user) throws UnsupportedEncodingException {
		return null;
	}

	@Override
	public User updateUser2FA(boolean use2fa) {
		return null;
	}

	@Override
	public List<String> getUsersFromSessionRegistry() {
		return Collections.emptyList();
	}

	@Override
	public NewLocationToken isNewLoginLocation(String username, String ip) {
		return null;
	}

	@Override
	public String isValidNewLocationToken(String token) {
		return null;
	}

	@Override
	// public String validatePasswordResetToken(String token) {
	// 	final PasswordResetToken passToken = passwordTokenRepository.findByToken(token);
	// 	return !isTokenFound(passToken) ? Constants.INVALIDTOKEN : isTokenExpired(passToken) ? Constants.EXPIRED : null;
	// }
public String validatePasswordResetToken(String token) {
    if (token == null || token.isEmpty()) {
        return "Invalid token";
    }
    
    PasswordResetToken passToken = passwordTokenRepository.findByToken(token);
    
    if (passToken == null) {
        return "Invalid token"; 
    }
    
   
    if (Timestamp.valueOf(passToken.getExpiryDate()).getTime() 
            - Timestamp.valueOf(CommonUtil.getLocalDateTime()).getTime() <= 0) {
        return Constants.TOKENEXPIRED;
    }
    
    return null; 
}
	private boolean isTokenFound(PasswordResetToken passToken) {
		return passToken != null;
	}

	private boolean isTokenExpired(PasswordResetToken passToken) {
//		final Calendar cal = Calendar.getInstance();
//		return passToken.getExpiryDate().before(cal.getTime());
		return passToken.getExpiryDate().isBefore(CommonUtil.getLocalDateTime());
	}

	public User findByLoginUserDetails() {
		return userRepository.findByEmail(SecurityUtil.getUserName());
	}

	public Result<User> emailExits(User userEmail) {

		Result<User> result = new Result<>();

		if (userEmail.getEmail() == null) {
			result.setCode(StringIteration.ERROR_CODE1);
			result.setMessage(StringIteration.EMAILSHOULDNOTBEEMPTY);
			return result;
		}

		String regex = "^(.+)@(.+)$";
		Pattern pattern = Pattern.compile(regex);
		Matcher matcher = pattern.matcher(userEmail.getEmail());

		if (!matcher.matches()) {
			result.setCode(StringIteration.ERROR_CODE1);
			result.setMessage(StringIteration.PLEASEENTERVALIDEMAILADDRESS);
			return result;
		}

		User u = userRepository.findByEmail(userEmail.getEmail());
//		mongoOperations.findOne(new Query(Criteria.where(Constants.EMAIL).is(userEmail.getEmail())),
//		User.class);

		if (u != null) {

			result.setCode(StringIteration.ERROR_CODE1);
			result.setMessage(StringIteration.EMAILADDRESSISALREADYEXISTS);

			return result;

		} else {
			result.setCode(StringIteration.SUCCESS_CODE);
			result.setMessage(StringIteration.NOTEXISTS);
		}

		return result;
	}

	public Result<User> phoneNumberExits(User phone) {

		Result<User> result = new Result<>();

		if (phone.getPhoneNo() == null) {
			result.setCode(StringIteration.ERROR_CODE1);
			result.setMessage(StringIteration.PHONENUMBERSHOULDNOTBEEMPTY);
			return result;
		}

		Pattern ptrn = Pattern.compile("(0/91)?[5-9][0-9]{9}");

		Matcher match = ptrn.matcher(phone.getPhoneNo());

		if (!match.matches()) {
			result.setCode(StringIteration.ERROR_CODE1);
			result.setMessage(StringIteration.PLEASEENTERVALIDPHONENUMBER);
			return result;
		}

		Optional<User> u = userRepository.findByPhoneNo(phone.getPhoneNo());
//		mongoOperations.findOne(new Query(Criteria.where(Constants.PHONENO).is(phone.getPhoneNo())),
//		User.class);
		if (u != null) {

			result.setCode(StringIteration.ERROR_CODE1);
			result.setMessage(StringIteration.PHONENUMBERALREADYEXISTS);
			return result;
		}

		else {
			result.setCode(StringIteration.SUCCESS_CODE);
			result.setMessage(StringIteration.NOTEXISTS);
		}

		return result;
	}

	public Result<UserPreference> create(UserPreference t) {

		Result<UserPreference> result = new Result<>();
		User userpreferance = userRepository.findByEmail(SecurityUtil.getUserName());
//		mongoOperations
//		.findOne(new Query(Criteria.where(Constants.EMAIL).is(SecurityUtil.getUserName())), User.class);
		if (userpreferance != null) {
			UserPreference up = userPreferanceRepository.findByUserId(userpreferance.getUserId());
//				mongoOperations.findOne(
//				new Query(Criteria.where(Constants.USERID).is(userpreferance.getUserId())), UserPreference.class);
			if (up != null) {
				if (t.getLanguage() != null) {
					up.setLanguage(t.getLanguage());
					up.setUserId(userpreferance.getUserId());
				}
				if (t.getCurrency() != null) {
					up.setCurrency(t.getCurrency());
					up.setUserId(userpreferance.getUserId());
				}
				if (t.getTimeZone() != null) {
					up.setTimeZone(t.getTimeZone());
				}
				if (t.getDateFormat() != null) {
					up.setDateFormat(t.getDateFormat());
				}

				userPreferanceRepository.save(up);
				result.setCode(StringIteration.SUCCESS_CODE);
				result.setMessage(StringIteration.UPDATEDSUCCESSFULLY);
				result.setData(up);
			}
		}
		return result;
	}

	public Result<MyProfile> myProfile() {
		Result<MyProfile> result = new Result<>();

		User u = userRepository.findByEmail(SecurityUtil.getUserName());
//		mongoOperations.findOne(new Query(Criteria.where(Constants.EMAIL).is(SecurityUtil.getUserName())),
//		User.class);
		if (u == null) {
			result.setCode(StringIteration.ERROR_CODE1);
			result.setMessage(StringIteration.USERNOTFOUND);
			return result;
		}

		MyProfile myProfile = new MyProfile();
		myProfile.setUser(u);

		result.setCode(StringIteration.SUCCESS_CODE);
		result.setMessage(StringIteration.USERISPRESENT);
		result.setData(myProfile);
		return result;
	}

	public Result<MyProfile> myProfileUpdate(MyProfile t) {

		Result<MyProfile> result = new Result<>();

		User u = userRepository.findByEmail(SecurityUtil.getUserName());
//		mongoOperations.findOne(new Query(Criteria.where(Constants.EMAIL).is(SecurityUtil.getUserName())),
//		User.class);

		MyProfile myProfile = new MyProfile();

		if (u != null) {
			u.setFirstName(t.getUser().getFirstName());
			u.setLastName(t.getUser().getLastName());
			u.setPhoneNo(t.getUser().getPhoneNo());
			u.setImageUrl(t.getUser().getImageUrl());
			userRepository.save(u);
			myProfile.setUser(u);
			result.setCode(StringIteration.SUCCESS_CODE);
			result.setMessage(StringIteration.USERUPDATEDSUCCESSFULLY);
			result.setData(myProfile);
			return result;

		}
		return result;

	}

	public VerificationToken update(VerificationToken t) {
		verificationTokenRepository.save(t);
		return t;
	}

	public List<User> findPaginated(int pageNo, int pageSize) {
		PageRequest paging = PageRequest.of(pageNo, pageSize);
		org.springframework.data.domain.Page<User> pagedResult = userRepository.findAll(paging);
		return pagedResult.toList();
	}

	@Override
	public void saveRegisteredUser(User user) {

	}

	@Override
	public void deleteUser(User user) {

	}

	@Override
	public void addUserLocation(User user, String ip) {

	}

	public Result<User> signUp(User t) {
		Result<User> result = new Result<>();
		try {
			User user1 = new User();
			String emailId = t.getEmail();

			if (emailId != null) {
				emailId = emailId.trim();
			}
			Optional<User> u = checkUserByEmail(emailId);
			Optional<User> u1 = verifyPhoneNo(t.getPhoneNo());

			if (!u.isPresent()) {
				if (!u1.isPresent()) {
					t.setNewUserValidateMobile(true);
					if (t.getUserId() == null) {
						t.setUserId(CommonUtil.getID());
					}
					t.setNewUserValidateWeb(true);
					t.setIsUserOnboarded(true);
					t.setOtpVerified(false);
					t.setStatus(Constants.INACTIVE);
					CommonUtil.setCreatedOn(t);
					
					Optional<Role> optional = roleRepository.findById(t.getRoleId());
					if(optional.isPresent()) {
						t.setRoleName(optional.get().getRoleName());
					}
					
					// t.setUserId(CommonUtil.getShortID("USR", userRepository.count()+1));
					long count = userRepository.count() + 1;
String newUserId = CommonUtil.getShortID("USR", count);
while (userRepository.findById(newUserId).isPresent()) {
    count++;
    newUserId = CommonUtil.getShortID("USR", count);
}
t.setUserId(newUserId);
					User user = userRepository.save(t);
					result.setCode(StringIteration.SUCCESS_CODE);
					result.setMessage(StringIteration.USERCREATEDSUCCESSFULLY);
					UserAuth auth = new UserAuth();
					auth.setUserAuthId(user.getUserId());
					auth.setEmailId(user.getEmail());
					auth.setUserId(user.getUserId());
					auth.setAuthEnabled(true);

					CommonUtil.setCreatedOn(auth);
					userAuthRepository.save(auth);

					// final String token = UUID.randomUUID().toString();

					// createVerificationTokenForUser(auth, token);
					UserAuth savedAuth = userAuthRepository.findById(user.getUserId())
        .orElseThrow(() -> new RuntimeException("UserAuth not found after save"));

					Optional<UserPreference> upOption = userPreferanceRepository.findById(user.getUserId());
					String language = Constants.EN;
					String timeZone = "Asia/Kolkata";
					String dateFormat = "MM/DD/YY";
					if (upOption.isPresent()) {
						language = upOption.get().getLanguage();
					} else {
						UserPreference preference = new UserPreference();
						preference.setLanguage(Constants.EN);
						preference.setTimeZone(timeZone);
						preference.setUserId(user.getUserId());
						preference.setDateFormat(dateFormat);
						preference.setPreferenceId(user.getUserId());
						userPreferanceRepository.save(preference);
					}

					final String token = UUID.randomUUID().toString();
					createVerificationTokenForUser(savedAuth, token);
					constructResendVerificationTokenEmail(token, savedAuth, language);


					// constructResendVerificationTokenEmail(token, auth, language);
					result.setData(user);
					return result;
				} else {
					result.setCode(StringIteration.ERROR_CODE1);
					result.setMessage(StringIteration.PHONENUMBERALREADYEXISTS);
					result.setData(user1);
					return result;
				}
			} else {
				result.setCode(StringIteration.ERROR_CODE1);
				result.setMessage(StringIteration.USEREMAILALREADYEXISTS);
				result.setData(user1);
				return result;
			}

		} catch (Exception e) {
			logger.error("", e);
		}
		return null;
	}

	@Override
	public Result<User> create(User t) {
		// TODO Auto-generated method stub
		return null;
	}

	public Page<User> userPagination(PageRequestData t) {

	    Pageable pageable = PageRequest.of(
	            t.getPage(),
	            t.getSize()
	    );

	    if (t.getSearch() != null && !t.getSearch().isEmpty() && !"".equalsIgnoreCase(t.getSearch()) ) {
	        return userRepository.findBySearchData(t.getSearch(), pageable);
	    } else {
	        return userRepository.findAllPages(pageable);
	    }
	}

	public List<UserDto> technicianList() {
		// TODO Auto-generated method stub
		return userRepository.technicianList();
	}

	public List<UserDto> userList() {
		// TODO Auto-generated method stub
		return userRepository.userList();
	}
}
