
package com.inspoworks.ats.api.security.controller;

import java.io.StringWriter;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.Base64;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.apache.velocity.VelocityContext;
import org.apache.velocity.app.Velocity;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Example;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.web.bind.annotation.CrossOrigin;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.ExpiredJwtException;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.context.request.WebRequest;

import com.inspoworks.ats.api.ConditionTypes;
import com.inspoworks.ats.api.PostgreTemplate;
import com.inspoworks.ats.api.base.constant.Constants;
import com.inspoworks.ats.api.base.constant.StringIteration;
import com.inspoworks.ats.api.base.exception.InvalidOldPasswordException;
import com.inspoworks.ats.api.base.exception.PasswordExpiredException;
import com.inspoworks.ats.api.base.model.Result;
import com.inspoworks.ats.api.base.service.NotificationService;
import com.inspoworks.ats.api.base.util.CommonUtil;
import com.inspoworks.ats.api.base.util.ConfigUtil;
import com.inspoworks.ats.api.masters.model.Organization;
import com.inspoworks.ats.api.masters.service.OrganizationService;
import com.inspoworks.ats.api.security.model.ChangePassword;
import com.inspoworks.ats.api.security.model.EmailTemplate;
import com.inspoworks.ats.api.security.model.LoginResponse;
import com.inspoworks.ats.api.security.model.NotificationTemplate;
import com.inspoworks.ats.api.security.model.OneTimePassword;
import com.inspoworks.ats.api.security.model.PasswordDto;
import com.inspoworks.ats.api.security.model.PasswordResetToken;
import com.inspoworks.ats.api.security.model.RefreshTokenRequest;
import com.inspoworks.ats.api.security.model.Register;
import com.inspoworks.ats.api.security.model.Role;
import com.inspoworks.ats.api.security.model.User;
import com.inspoworks.ats.api.security.model.UserAuth;
import com.inspoworks.ats.api.security.model.UserMapper;
import com.inspoworks.ats.api.security.model.UserSession;
import com.inspoworks.ats.api.security.model.VerificationToken;
import com.inspoworks.ats.api.security.repository.OneTimePasswordRepository;
import com.inspoworks.ats.api.security.repository.PasswordResetTokenRepository;
import com.inspoworks.ats.api.security.repository.RoleRepository;
import com.inspoworks.ats.api.security.repository.UserAuthRepository;
import com.inspoworks.ats.api.security.repository.UserRepository;
import com.inspoworks.ats.api.security.repository.UserSessionRepository;
import com.inspoworks.ats.api.security.repository.VerificationTokenRepository;
import com.inspoworks.ats.api.security.service.EmailService;
import com.inspoworks.ats.api.security.service.EmailTemplateService;
import com.inspoworks.ats.api.security.service.MobilePinService;
import com.inspoworks.ats.api.security.service.NotificationTemplateService;
import com.inspoworks.ats.api.security.service.RateLimitService;
import com.inspoworks.ats.api.security.service.SecurityService;
import com.inspoworks.ats.api.security.service.UserService;
import com.inspoworks.ats.api.security.util.JwtUtil;
import com.inspoworks.ats.api.security.util.SecurityUtil;

import jakarta.persistence.EntityManager;
import jakarta.persistence.criteria.Predicate;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;

@CrossOrigin
@RestController
public class SecurityController implements Constants {

	private Logger logger = LogManager.getLogger(SecurityController.class);

	private final SecurityService securityService;

	private final MobilePinService mobilePinService;

	private final UserService myUserDetailsService;

	private final JwtUtil jwtTokenUtil;

	private final UserRepository userRepository;

	private final UserAuthRepository userAuthRepository;

	private final AuthenticationManager authenticationManager;

	private final VerificationTokenRepository verificationTokenRepository;

	private final UserSessionRepository userSessionRepository;

	private final EmailTemplateService emailTemplateService;

	private final EmailService emailService;

	private final NotificationTemplateService notificationTemplateService;

	private final NotificationService notificationService;

	private final PasswordResetTokenRepository resetTokenRepository;

	private final RoleRepository roleRepository;

	private final OrganizationService organizationService;

	private final RateLimitService rateLimitService;

	public SecurityController(SecurityService securityService, MobilePinService mobilePinService,
			UserService myUserDetailsService, JwtUtil jwtTokenUtil, UserRepository userRepository,
			UserAuthRepository userAuthRepository, AuthenticationManager authenticationManager,
			VerificationTokenRepository verificationTokenRepository, UserSessionRepository userSessionRepository,
			EmailTemplateService emailTemplateService, EmailService emailService,
			NotificationTemplateService notificationTemplateService, NotificationService notificationService,
			PasswordResetTokenRepository resetTokenRepository, RoleRepository roleRepository,
			OrganizationService organizationService, OneTimePasswordRepository oneTimePasswordRepository,
			EntityManager manager, RateLimitService rateLimitService) {
		super();
		this.securityService = securityService;
		this.mobilePinService = mobilePinService;
		this.myUserDetailsService = myUserDetailsService;
		this.jwtTokenUtil = jwtTokenUtil;
		this.userRepository = userRepository;
		this.userAuthRepository = userAuthRepository;
		this.authenticationManager = authenticationManager;
		this.verificationTokenRepository = verificationTokenRepository;
		this.userSessionRepository = userSessionRepository;
		this.emailTemplateService = emailTemplateService;
		this.emailService = emailService;
		this.notificationTemplateService = notificationTemplateService;
		this.notificationService = notificationService;
		this.resetTokenRepository = resetTokenRepository;
		this.roleRepository = roleRepository;
		this.organizationService = organizationService;
		this.oneTimePasswordRepository = oneTimePasswordRepository;
		this.manager = manager;
		this.rateLimitService = rateLimitService;
	}

	@GetMapping(value = "/hello")
	public String hello() {
		return " Hello World ";
	}

	@PostMapping(value = "/register")
	public Result<User> signUp(@RequestBody Register t) {
		Result<User> result = new Result<>();
		
		try {
			// Validate and assign role
			String roleIdToAssign = validateAndGetRoleId("1");
			
			User user = new User();
			user.setRoleId(roleIdToAssign);
			user.setEmail(t.getEmail());
			user.setFirstName(t.getFirstName());
			user.setLastName(t.getLastName());
			user.setPhoneNo(t.getPhoneNo());

			Organization org = new Organization();
			org.setOrgName(t.getOrgName());
			org.setOrgId(ConfigUtil.generatePrimaryKey());
			organizationService.create(org);
			
			
			Result<User> signUpResult = myUserDetailsService.signUp(user);
			if (signUpResult != null) {
				return signUpResult;
			} else {
				result.setCode(StringIteration.ERROR_CODE1);
				result.setMessage("Registration failed");
				return result;
			}
		} catch (Exception e) {
			logger.error("Error during registration", e);
			result.setCode(StringIteration.ERROR_CODE1);
			result.setMessage("Registration failed: " + e.getMessage());
			return result;
		}
	}

	/**
	 * Validates the provided roleId and returns a valid roleId to assign.
	 * If roleId is null, empty, or invalid, returns the default roleId.
	 * 
	 * @param requestedRoleId The roleId from registration request (can be null)
	 * @return Valid roleId to assign to the user
	 */
	private String validateAndGetRoleId(String requestedRoleId) {
		// If no roleId provided, use default
		if (requestedRoleId == null || requestedRoleId.trim().isEmpty()) {
			String defaultRole = "1";
			if (defaultRole != null && !defaultRole.isEmpty()) {
				// Verify default role exists
				System.out.println("working");
				Optional<Role> defaultRoleOpt = roleRepository.findByRoleId(defaultRole);
				if (defaultRoleOpt.isPresent()) {
					logger.debug("Using default role for registration: {}", defaultRole);
					return defaultRole;
				} else {
					logger.warn("Default role {} not found in database, falling back to employee role", defaultRole);
				}
			}
			// Fallback to employee role if default not configured or not found
			String employeeRole = ConfigUtil.getEmployesRoleId();
			if (employeeRole != null && !employeeRole.isEmpty()) {
				Optional<Role> employeeRoleOpt = roleRepository.findByRoleId(employeeRole);
				if (employeeRoleOpt.isPresent()) {
					return employeeRole;
				}
			}
			throw new IllegalStateException("No valid default role configured. Please configure role.default or role.employe.");
		}

		// Validate requested roleId exists in database
		Optional<Role> roleOpt = roleRepository.findByRoleId(requestedRoleId);
		if (roleOpt.isPresent()) {
			logger.debug("Using requested role for registration: {}", requestedRoleId);
			return requestedRoleId;
		} else {
			logger.warn("Requested roleId {} not found in database, using default role", requestedRoleId);
			// Use default role if requested role doesn't exist
			String defaultRole = ConfigUtil.getDefaultRoleId();
			if (defaultRole != null && !defaultRole.isEmpty()) {
				Optional<Role> defaultRoleOpt = roleRepository.findByRoleId(defaultRole);
				if (defaultRoleOpt.isPresent()) {
					return defaultRole;
				}
			}
			// Final fallback to employee role
			String employeeRole = ConfigUtil.getEmployesRoleId();
			if (employeeRole != null && !employeeRole.isEmpty()) {
				Optional<Role> employeeRoleOpt = roleRepository.findByRoleId(employeeRole);
				if (employeeRoleOpt.isPresent()) {
					return employeeRole;
				}
			}
			throw new IllegalStateException("Requested role not found and no valid default role configured.");
		}
	}

	// @GetMapping(value = "/login")
	// public ResponseEntity<LoginResponse> doLogin(@RequestHeader HttpHeaders headers, HttpServletRequest request)
	// 		throws PasswordExpiredException {
	// 	try {
	// 		// Extract Basic Auth credentials from Authorization header
	// 		List<String> authHeaders = headers.get(Constants.AUTHORIZATION);
	// 		if (authHeaders == null || authHeaders.isEmpty()) {
	// 			return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
	// 					.header("WWW-Authenticate", "Basic realm=\"Application\"")
	// 					.build();
	// 		}

	// 		String authHeader = authHeaders.get(0);
	// 		if (!authHeader.startsWith("Basic ")) {
	// 			return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
	// 					.header("WWW-Authenticate", "Basic realm=\"Application\"")
	// 					.build();
	// 		}

	// 		// Decode Basic Auth credentials
	// 		String encodedCredentials = authHeader.substring(6); // Remove "Basic "
	// 		String credentials;
	// 		try {
	// 			credentials = new String(Base64.getDecoder().decode(encodedCredentials));
	// 		} catch (IllegalArgumentException e) {
	// 			logger.warn("Invalid Base64 encoding in Basic Auth header");
	// 			return ResponseEntity.status(HttpStatus.BAD_REQUEST).build();
	// 		}

	// 		String[] credentialParts = credentials.split(":", 2);
	// 		if (credentialParts.length != 2) {
	// 			return ResponseEntity.status(HttpStatus.BAD_REQUEST).build();
	// 		}

	// 		String username = credentialParts[0];
	// 		String password = credentialParts[1];

	// 		String clientIp = getClientIp(request);
	// 		String rateLimitKey = username + "@" + clientIp;

	// 		// Check rate limit
	// 		if (!rateLimitService.isLoginAllowed(rateLimitKey)) {
	// 			logger.warn("Login rate limit exceeded for user: {}", username);
	// 			return ResponseEntity.status(HttpStatus.TOO_MANY_REQUESTS)
	// 					.header("X-RateLimit-Remaining", "0")
	// 					.build();
	// 		}

	// 		try {
	// 			// Authenticate using Spring Security
	// 			authenticationManager.authenticate(new UsernamePasswordAuthenticationToken(username, password));

	// 			Optional<UserAuth> authOpt = userAuthRepository.findByEmailId(username);
	// 			if (authOpt.isEmpty()) {
	// 				logger.warn("Authentication record not found for user: {}", username);
	// 				rateLimitService.recordFailure("login", rateLimitKey);
	// 				return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
	// 			}

	// 			UserAuth auth = authOpt.get();
	// 			Optional<User> user = userRepository.findById(auth.getUserId());
	// 			user.ifPresent(u -> {
	// 				u.setOnline(true);
	// 				userRepository.save(u);
	// 			});

	// 			String sessionId = updateUserSession(request, auth);
	// 			Map<String, Object> claims = new HashMap<>();
	// 			claims.put(SESSIONID, sessionId);
	// 			final String accessToken = jwtTokenUtil.createAccessToken(claims, username);
	// 			final String refreshToken = jwtTokenUtil.createRefreshToken(claims, username);

	// 			LoginResponse userMapper = myUserDetailsService.findUserById(auth.getUserId());
	// 			userMapper.setToken(accessToken);
	// 			userMapper.setRefreshToken(refreshToken);
				
	// 			// Record successful login (reset rate limit)
	// 			rateLimitService.recordSuccess("login", rateLimitKey);
	// 			return ResponseEntity.ok(userMapper);

	// 		} catch (BadCredentialsException e) {
	// 			rateLimitService.recordFailure("login", rateLimitKey);
	// 			logger.warn("Invalid credentials for user: {}", username);
	// 			throw new PasswordExpiredException(Constants.INCORRECTUSERNAMEORPASSWORD, e);
	// 		} catch (DisabledException d) {
	// 			rateLimitService.recordFailure("login", rateLimitKey);
	// 			logger.warn("Disabled user attempted login: {}", username);
	// 			throw new PasswordExpiredException(StringIteration.USERHASBEENDISABLEDPLEASECONTACTADMINISTRATION, d);
	// 		}

	// 	} catch (PasswordExpiredException e) {
	// 		logger.error(LOGINERROR, e);
	// 		throw e;
	// 	} catch (Exception e) {
	// 		logger.error("Unexpected error during login", e);
	// 		return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
	// 	}

	// }


	@GetMapping(value = "/login")
public ResponseEntity<LoginResponse> doLogin(
        @RequestHeader HttpHeaders headers,
        @RequestHeader(value = "Remember-Me", defaultValue = "false") String rememberMe,
        HttpServletRequest request) throws PasswordExpiredException {
    try {
        List<String> authHeaders = headers.get(Constants.AUTHORIZATION);
        if (authHeaders == null || authHeaders.isEmpty()) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .header("WWW-Authenticate", "Basic realm=\"Application\"")
                    .build();
        }

        String authHeader = authHeaders.get(0);
        if (!authHeader.startsWith("Basic ")) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .header("WWW-Authenticate", "Basic realm=\"Application\"")
                    .build();
        }

        String encodedCredentials = authHeader.substring(6);
        String credentials;
        try {
            credentials = new String(Base64.getDecoder().decode(encodedCredentials));
        } catch (IllegalArgumentException e) {
            logger.warn("Invalid Base64 encoding in Basic Auth header");
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).build();
        }

        String[] credentialParts = credentials.split(":", 2);
        if (credentialParts.length != 2) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).build();
        }

        String username = credentialParts[0];
        String password = credentialParts[1];

        String clientIp = getClientIp(request);
        String rateLimitKey = username + "@" + clientIp;

        if (!rateLimitService.isLoginAllowed(rateLimitKey)) {
            logger.warn("Login rate limit exceeded for user: {}", username);
            return ResponseEntity.status(HttpStatus.TOO_MANY_REQUESTS)
                    .header("X-RateLimit-Remaining", "0")
                    .build();
        }

        try {
            authenticationManager.authenticate(new UsernamePasswordAuthenticationToken(username, password));

            Optional<UserAuth> authOpt = userAuthRepository.findByEmailId(username);
            if (authOpt.isEmpty()) {
                logger.warn("Authentication record not found for user: {}", username);
                rateLimitService.recordFailure("login", rateLimitKey);
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
            }

            UserAuth auth = authOpt.get();
            Optional<User> user = userRepository.findById(auth.getUserId());
            user.ifPresent(u -> {
                u.setOnline(true);
                userRepository.save(u);
            });

            String sessionId = updateUserSession(request, auth);
            Map<String, Object> claims = new HashMap<>();
            claims.put(SESSIONID, sessionId);

            
            logger.info(">>>>>> rememberMe value received: [{}]", rememberMe);

            final String accessToken;
            if ("true".equalsIgnoreCase(rememberMe.trim())) {
                logger.info(">>>>>> ENTERING 4 DAY TOKEN BLOCK");
                long rememberMeExpiry = 4 * 24 * 60 * 60 * 1000L; // 4 days in milliseconds
                accessToken = jwtTokenUtil.createTokenWithExpiry(claims, username, rememberMeExpiry);
            } else {
                logger.info(">>>>>> ENTERING NORMAL TOKEN BLOCK");
                accessToken = jwtTokenUtil.createAccessToken(claims, username);
            }

            LoginResponse userMapper = myUserDetailsService.findUserById(auth.getUserId());
            userMapper.setToken(accessToken);
          

            rateLimitService.recordSuccess("login", rateLimitKey);
            return ResponseEntity.ok(userMapper);

        } catch (BadCredentialsException e) {
            rateLimitService.recordFailure("login", rateLimitKey);
            logger.warn("Invalid credentials for user: {}", username);
            throw new PasswordExpiredException(Constants.INCORRECTUSERNAMEORPASSWORD, e);
        } catch (DisabledException d) {
            rateLimitService.recordFailure("login", rateLimitKey);
            logger.warn("Disabled user attempted login: {}", username);
            throw new PasswordExpiredException(StringIteration.USERHASBEENDISABLEDPLEASECONTACTADMINISTRATION, d);
        }

    } catch (PasswordExpiredException e) {
        logger.error(LOGINERROR, e);
        throw e;
    } catch (Exception e) {
        logger.error("Unexpected error during login", e);
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
    }
}


private String getClientIp(HttpServletRequest request) {
		String ip = request.getHeader("X-Forwarded-For");
		if (ip == null || ip.isEmpty() || "unknown".equalsIgnoreCase(ip)) {
			ip = request.getHeader("X-Real-IP");
		}
		if (ip == null || ip.isEmpty() || "unknown".equalsIgnoreCase(ip)) {
			ip = request.getRemoteAddr();
		}
		// Handle multiple IPs in X-Forwarded-For
		if (ip != null && ip.contains(",")) {
			ip = ip.split(",")[0].trim();
		}
		return ip != null ? ip : "unknown";
	}

	private String updateUserSession(HttpServletRequest request, UserAuth auth) {

		UserSession session = new UserSession();
		session.setCityName(StringIteration.SPACE);
		session.setCountryName(StringIteration.SPACE);
		session.setPostal(StringIteration.SPACE);
		session.setState(StringIteration.SPACE);
		session.setCreatedBy(auth.getEmailId());
//		session.setCreatedOn(CommonUtil.getLocalDateTime(auth.getEmailId()));
		session.setLastUpdatedOn(CommonUtil.getLocalDateTime(auth.getEmailId()));

		String origin = request.getHeader("Origin");
		if (origin != null) {
			String[] s = origin.split("/");
			if (s.length > 2) {
				String[] address = s[2].split(":");
				session.setIp(address[0]);
			}
		}

		String ip = com.inspoworks.ats.api.security.util.HttpUtils.getRequestIP(request);
		logger.debug("Session IP: {}", ip);

		session.setSessionId(CommonUtil.getID());

		session.setStatus(Constants.LOGIN);
		session.setUserId(auth.getUserId());
		session.setUserAgent(request.getHeader(Constants.USERAGENT));
		userSessionRepository.save(session);
		return session.getSessionId();
	}

	// @PutMapping(value = "/signout")
	// public Result<Object> doLogout(@RequestHeader HttpHeaders request, HttpServletRequest r) {
	// 	Result<Object> result = new Result<>();
	// 	final String authorizationHeader = r.getHeader(Constants.AUTHORIZATION);
	// 	try {
	// 		if (authorizationHeader != null && authorizationHeader.startsWith(Constants.BEARER)) {
	// 			String token = authorizationHeader.substring(7);
	// 			Map<?, ?> u = jwtTokenUtil.extractAllClaims(token);
	// 			String sessionId = (String) u.get(Constants.SESSIONID);

	// 			Optional<UserSession> usOption = userSessionRepository.findById(sessionId);

	// 			if (usOption.isPresent()) {
	// 				UserSession us = usOption.get();
	// 				us.setStatus(Constants.LOGOUT);
	// 				us.setModifiedBy(SecurityUtil.getUserName());
	// 				us.setModifiedOn(new Date());
	// 				userSessionRepository.save(us);

	// 				Optional<User> optionUser = userRepository.findById(us.getUserId());
	// 				if (optionUser.isPresent()) {
	// 					User userupdate = optionUser.get();
	// 					userupdate.setOnline(false);
	// 					userRepository.save(userupdate);
	// 				}

	// 			}

	// 			result.setCode(StringIteration.SUCCESS_CODE);
	// 			result.setMessage(Constants.LOGOUTDONE);
	// 		} else {
	// 			result.setCode(StringIteration.ERROR_CODE1);
	// 			result.setMessage(Constants.TOKENREQUIRED);
	// 		}
	// 	} catch (Exception e) {
	// 		e.printStackTrace();
	// 		result.setCode(StringIteration.ERROR_CODE1);
	// 		result.setMessage(Constants.TOKENREQUIRED);
	// 		return result;
	// 	}
	// 	return result;
	// }


@PutMapping(value = "/signout")
public Result<Object> doLogout(@RequestHeader HttpHeaders request, HttpServletRequest r) {
    Result<Object> result = new Result<>();
    final String authorizationHeader = r.getHeader(Constants.AUTHORIZATION);
    try {
        if (authorizationHeader != null && authorizationHeader.startsWith(Constants.BEARER)) {
            String token = authorizationHeader.substring(7);

            Map<?, ?> u = jwtTokenUtil.extractAllClaimsIgnoreExpiry(token);

            String sessionId = (String) u.get(Constants.SESSIONID);

            Optional<UserSession> usOption = userSessionRepository.findById(sessionId);

            if (usOption.isPresent()) {
                UserSession us = usOption.get();

                // ✅ Check if already logged out
                if (Constants.LOGOUT.equals(us.getStatus())) {
                    result.setCode(StringIteration.SUCCESS_CODE);
                    result.setMessage(Constants.LOGOUTDONE);
                    return result;
                }

                us.setStatus(Constants.LOGOUT);
                us.setModifiedBy(SecurityUtil.getUserName());
                us.setModifiedOn(new Date());
                userSessionRepository.save(us);

                Optional<User> optionUser = userRepository.findById(us.getUserId());
                if (optionUser.isPresent()) {
                    User userupdate = optionUser.get();
                    userupdate.setOnline(false);
                    userRepository.save(userupdate);
                }
            } else {
                // ✅ Session not found, still return success
                result.setCode(StringIteration.SUCCESS_CODE);
                result.setMessage(Constants.LOGOUTDONE);
                return result;
            }

            result.setCode(StringIteration.SUCCESS_CODE);
            result.setMessage(Constants.LOGOUTDONE);

        } else {
            result.setCode(StringIteration.ERROR_CODE1);
            result.setMessage(Constants.TOKENREQUIRED);
        }
    } catch (ExpiredJwtException e) {
        // ✅ Handle expired token explicitly
        try {
            String sessionId = (String) e.getClaims().get(Constants.SESSIONID);
            Optional<UserSession> usOption = userSessionRepository.findById(sessionId);
            if (usOption.isPresent()) {
                UserSession us = usOption.get();
                us.setStatus(Constants.LOGOUT);
                us.setModifiedOn(new Date());
                userSessionRepository.save(us);

                Optional<User> optionUser = userRepository.findById(us.getUserId());
                if (optionUser.isPresent()) {
                    User userupdate = optionUser.get();
                    userupdate.setOnline(false);
                    userRepository.save(userupdate);
                }
            }
            result.setCode(StringIteration.SUCCESS_CODE);
            result.setMessage(Constants.LOGOUTDONE);
        } catch (Exception ex) {
            ex.printStackTrace();
            result.setCode(StringIteration.ERROR_CODE1);
            result.setMessage(Constants.TOKENREQUIRED);
        }
    } catch (Exception e) {
        e.printStackTrace();
        result.setCode(StringIteration.ERROR_CODE1);
        result.setMessage(Constants.TOKENREQUIRED);
    }
    return result;
}



	@PostMapping(value = "/refresh-token")
	public ResponseEntity<LoginResponse> refreshToken(@RequestBody RefreshTokenRequest refreshRequest) {
		if (refreshRequest == null || refreshRequest.getRefreshToken() == null) {
			return ResponseEntity.status(HttpStatus.BAD_REQUEST).build();
		}

		try {
			Claims refreshClaims = jwtTokenUtil.extractRefreshClaims(refreshRequest.getRefreshToken());
			String username = refreshClaims.getSubject();
			String sessionId = (String) refreshClaims.get(SESSIONID);

			if (!jwtTokenUtil.validateRefreshToken(refreshRequest.getRefreshToken(), username)) {
				return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
			}

			UserSession userSession = userSessionRepository.findBySessionId(sessionId);
			if (userSession == null) {
				return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
			}

			long minutes = CommonUtil.getDateDiff(userSession.getLastUpdatedOn(),
					CommonUtil.getLocalDateTime(userSession.getCreatedBy()), TimeUnit.MINUTES);
			if (minutes > ConfigUtil.getSessionTimeout()) {
				userSession.setStatus(Constants.EXPIRED);
				userSessionRepository.save(userSession);
				return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
			}

			// Refresh session last access
			userSession.setLastUpdatedOn(CommonUtil.getLocalDateTime(userSession.getCreatedBy()));
			userSessionRepository.save(userSession);

			Map<String, Object> claims = new HashMap<>();
			claims.put(SESSIONID, sessionId);
			String newAccessToken = jwtTokenUtil.createAccessToken(claims, username);
			String newRefreshToken = jwtTokenUtil.createRefreshToken(claims, username);

			Optional<UserAuth> auth = userAuthRepository.findByEmailId(username);
			if (auth.isEmpty()) {
				return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
			}

			LoginResponse userMapper = myUserDetailsService.findUserById(auth.get().getUserId());
			userMapper.setToken(newAccessToken);
			// userMapper.setRefreshToken(newRefreshToken);
			return ResponseEntity.ok(userMapper);

		} catch (Exception e) {
			logger.error("Error refreshing token", e);
			return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
		}
	}

	public Optional<User> checkUserByEmail(String email) {
		try {
			return userRepository.email(email);
		} catch (Exception e) {
			logger.error(StringIteration.SPACE, e);
		}

		return Optional.empty();
	}

	@PostMapping(value = "/set-mobile-pin")
	public Result<String> updateMobilePin(@RequestBody UserAuth authendication) {
		Result<String> result = new Result<>();
		try {
			// TODO: Implement user authentication update
			// UserAuth data =
			// userAuthRepository.updatePassCodeAndPassword(authendication.getPasscode(),
			// authendication.getPasscode());
			// or
			// UserAuth data = mongoOperations.findAndModify(
			// new Query(Criteria.where(Constants.EMAILID).is(authendication.getEmailId())),
			// update,
			// UserAuth.class);
			UserAuth data = null; // Placeholder - will be set when implementation is complete
			if (data == null) {
				result.setCode(StringIteration.ERROR_CODE1);
				result.setMessage(USERNOTFOUND);
				return result;
			}
			// This code is unreachable until data assignment is implemented
			// result.setCode(StringIteration.SUCCESS_CODE);
			// result.setMessage(StringIteration.MOBILEPINSETSUCCESSFULLY);
		} catch (Exception e) {
			result.setCode(StringIteration.ERROR_CODE1);
			result.setMessage(StringIteration.ERRORWHILEUPDATEMOBILEPIN);
			logger.error(StringIteration.UPDATEMOBILEPIN, e);
		}
		return result;
	}

	@GetMapping(value = "/check-mobile-pin-status/{emailId}")
	public Result<String> checkMobilePinStatus(@PathVariable String emailId) {
		Result<String> result = new Result<>();
		try {
			Optional<UserAuth> data = userAuthRepository.findByEmailId(emailId);
			if (!data.isPresent()) {
				result.setCode(StringIteration.ERROR_CODE1);
				result.setMessage(StringIteration.USERNOTFOUND);
			} else {
				if (data.get().getPassword() != null && data.get().getPasscode() != null) {
					result.setCode(StringIteration.SUCCESS_CODE2);
					result.setMessage(StringIteration.PINUPDATED);
				} else {
					result.setCode(StringIteration.ERROR_CODE7);
					result.setMessage(StringIteration.PINNOTUPDATED);
				}
			}
		} catch (Exception e) {
			result.setCode(StringIteration.ERROR_CODE1);
			result.setMessage(ERROR);
			logger.error(StringIteration.CHECKMOBILEPINSTATUS, e);
		}
		return result;
	}

	@GetMapping(value = "/check-user-exist/{email}")
	public Result<UserMapper> validateUsername(@PathVariable String email) {
		Result<UserMapper> result = new Result<>();
		try {
			Optional<User> user = userRepository.email(email);
			if (user.isPresent()) {
				final String token = jwtTokenUtil.generateToken(user.get().getEmail());
				UserMapper um = new UserMapper();
				um.setToken(token);
				um.setUser(user.get());
				result.setCode(StringIteration.SUCCESS_CODE);
				result.setMessage(StringIteration.USERISVALID);
				result.setData(um);
			} else {
				result.setCode(StringIteration.ERROR_CODE1);
				result.setMessage(StringIteration.USERNOTFOUND);
			}
		} catch (Exception e) {
			result.setCode(StringIteration.ERROR_CODE1);
			result.setMessage(ERROR + e);

			logger.error(StringIteration.VALIDATEUSERNAME, e);
		}
		return result;
	}

	@Autowired
	OneTimePasswordRepository oneTimePasswordRepository;

	@Autowired
	private EntityManager manager;

	@GetMapping(value = "/validate-otp")
	public Result<String> validateOtp(@RequestParam("otp") String otp) {
		Result<String> result = new Result<>();
		try {
			String email = SecurityUtil.getUserName();
			OneTimePassword o = oneTimePasswordRepository.findByEmailId(email);
			if (o == null || !o.getOtp().equals(otp)) {
				result.setCode(StringIteration.ERROR_CODE1);
				result.setMessage(Constants.INVALIDOTP);
				return result;
			}

//			RestTemplate restTemplate = new RestTemplate();
//			HttpHeaders headers = new HttpHeaders();
//			headers.setAccept(Arrays.asList(MediaType.APPLICATION_JSON));
//			HttpEntity<String> entity = new HttpEntity<>(headers);
//
//			logger.error(restTemplate);
//			String s = restTemplate
//					.exchange("https://2factor.in/API/V1/c4876343-4259-11ed-9c12-0200cd936042/SMS/VERIFY/"
//							+ o.getOtpSessionId() + " /" + o.getOtp(), HttpMethod.GET, entity, String.class)
//					.getBody();
//
//			logger.error(s);
//			JsonObject jsonObject = JsonParser.parseString(s).getAsJsonObject();
//
//			String status = jsonObject.get(Constants.TWO_FACTOR_RESPONSE_STATUS).getAsString();
//			logger.error(status);
//			if (status.equals(Constants.SUCCESS)) {
//				Calendar cal = Calendar.getInstance();
////				logger.info(((o.getExpiryDate().getTime() - cal.getTime().getTime()) <= 0));
//				if ((Timestamp.valueOf(o.getExpiryDate()).getTime()
//						- Timestamp.valueOf(CommonUtil.getLocalDateTime()).getTime()) <= 0) {
//					result.setCode(StringIteration.ERROR_CODE1);
//					result.setMessage(Constants.OTPISEXPIRED);
//					return result;
//
//				} 
			User u = userRepository.findByEmail(SecurityUtil.getUserName());
//			mongoOperations.findOne(
//			new Query(Criteria.where(Constants.EMAIL).is(SecurityUtil.getUserName())), User.class);

			if (u != null) {

				u.setIsUserOnboarded(true);
				u.setStatus(Constants.ACTIVE);
				u.setOtpVerified(true);
				userRepository.save(u);

				result.setCode(StringIteration.SUCCESS_CODE);
				result.setMessage(StringIteration.OTPVALIDATEDSUCCESSFULLY);
				return result;
			} else {
				result.setCode(StringIteration.ERROR_CODE1);
				result.setMessage(Constants.INVALIDOTP);
			}

		} catch (Exception e) {
			result.setCode(StringIteration.ERROR_CODE1);
			result.setMessage(Constants.ERROR);
			logger.error(StringIteration.SPACE, e);
		}
		return result;
	}

	public void sendNotificationtoDoctorForApproval(User user) {

		NotificationTemplate notificationTemplate = notificationTemplateService.findById("DR ONBOARDING_COMPLETED");
		List<User> admins = userRepository.findByRoleId(ConfigUtil.getAdminRoleId());
//		mongoOperations.find(query, User.class);
		for (User us : admins) {
			if (us != null) {
				VelocityContext context = new VelocityContext();
				context.put("fullname", user.getFirstName() + " " + user.getLastName());
				StringWriter swout = new StringWriter();
				String templateStr = notificationTemplate.getNotificationTemplate();
				Velocity.evaluate(context, swout, StringIteration.LOGTAGNAME, templateStr);
				notificationService.notifications(us.getUserId(), notificationTemplate.getSubject(), swout.toString(),
						" ");
			}

		}
	}

	/*
	 * 
	 * Notification to admin when caretaker onboarded
	 * 
	 */
	public void sendNotificationtoAdminForCaretaker(User user) {

		NotificationTemplate notificationTemplate = notificationTemplateService.findById("CT ONBOARDING_COMPLETED");
		List<User> admins = userRepository.findByRoleId(ConfigUtil.getAdminRoleId());
//		mongoOperations.find(query, User.class);
		for (User us : admins) {
			if (us != null) {
				VelocityContext context = new VelocityContext();
				context.put("fullname", user.getFirstName() + " " + user.getLastName());
				StringWriter swout = new StringWriter();
				String templateStr = notificationTemplate.getNotificationTemplate();
				Velocity.evaluate(context, swout, StringIteration.LOGTAGNAME, templateStr);
				notificationService.notifications(us.getUserId(), notificationTemplate.getSubject(), swout.toString(),
						" ");
			}
		}
	}

	@GetMapping(value = "/generate-otp")
	public Result<String> generateOtp() {
		Result<String> result = new Result<>();
		try {
			String email = SecurityUtil.getUserName();
			
			// Check rate limit
			if (!rateLimitService.isOtpGenerationAllowed(email)) {
				logger.warn("OTP generation rate limit exceeded for user: {}", email);
				result.setCode(StringIteration.ERROR_CODE1);
				result.setMessage("Too many OTP requests. Please try again later.");
				return result;
			}

			Optional<UserAuth> ua = userAuthRepository.findByEmailId(email);

			if (ua.isPresent()) {
				UserAuth userAuth = ua.get();

				OneTimePassword o = new OneTimePassword();
				o.setEmailId(userAuth.getEmailId());
				List<OneTimePassword> list = oneTimePasswordRepository.findAll(Example.of(o));

				if (!list.isEmpty()) {
					for (OneTimePassword op : list) {
						oneTimePasswordRepository.delete(op);
					}
				}

				// TODO: Implement SMS OTP sending
				// User u = userRepository.findByEmail(userAuth.getEmailId());
				// RestTemplate restTemplate = new RestTemplate();
				// HttpHeaders headers = new HttpHeaders();
				// headers.setAccept(Arrays.asList(MediaType.APPLICATION_JSON));
				// HttpEntity<String> entity = new HttpEntity<>(headers);
				// String s = restTemplate
//						.exchange(
//								"https://2factor.in/API/V1/c4876343-4259-11ed-9c12-0200cd936042/SMS/+91"
//										+ u.getPhoneNo() + " /AUTOGEN2/WelldercareOTP",
//								HttpMethod.GET, entity, String.class)
//						.getBody();
//				System.err.println("OTP" + s);
//				JsonObject jsonObject = JsonParser.parseString(s).getAsJsonObject();
//				String status = jsonObject.get(Constants.TWO_FACTOR_RESPONSE_STATUS).getAsString();
//				String otpSessionId = jsonObject.get(Constants.TWO_FACTOR_RESPONSE_DETAILS).getAsString();
//				String otp = jsonObject.get(Constants.TWO_FACTOR_RESPONSE_OTP).getAsString();

//				if (status.equals(Constants.ERROR)) {
//					result.setCode(StringIteration.ERROR_CODE1);
//					result.setMessage(otpSessionId);
//					return result;
//				} else {
				String otp = "123456";

				OneTimePassword oneTimePassword = new OneTimePassword(otp, null, userAuth.getUserId(),
						userAuth.getEmailId());
				oneTimePassword.setId(System.currentTimeMillis());
				oneTimePasswordRepository.save(oneTimePassword);
				rateLimitService.recordSuccess("otp", email);
				result.setCode(StringIteration.SUCCESS_CODE);
				result.setMessage(StringIteration.OTPGENERATEDSUCCESSFULLY);

			} else {
				rateLimitService.recordFailure("otp", email);
				result.setCode(StringIteration.ERROR_CODE1);
				result.setMessage(Constants.INVALIDUSER);
			}

		} catch (Exception e) {
			String email = SecurityUtil.getUserName();
			rateLimitService.recordFailure("otp", email);
			result.setCode(StringIteration.ERROR_CODE1);
			result.setMessage(Constants.ERROR);
			logger.error("Error generating OTP", e);
		}
		return result;
	}

	@PostMapping(value = "/change_password")
	public Result<String> doPasswordChange(@RequestHeader HttpHeaders request, @RequestBody ChangePassword password) {
		List<String> channelList = request.get(Constants.CHANNEL);
		Result<String> result = new Result<>();
		result.setCode(StringIteration.ERROR_CODE1);
		if (password == null || channelList == null)
			return result;
		boolean b = securityService.doPasswordChange(channelList.get(0), password);
		if (b) {
			result.setCode(StringIteration.SUCCESS_CODE);
			result.setMessage(StringIteration.PASSWORDCHANGEDSUCCESSFULLY);
		} else {
			result.setCode(StringIteration.ERROR_CODE1);
			result.setMessage(StringIteration.ERRORWHILECHANGINGTHEPASSWORD);
		}
		return result;
	}

	// Change user password
	@PostMapping("/updatePassword")
	@ResponseBody
	public Result<String> changeUserPassword(final Locale locale, @RequestBody @Valid PasswordDto passwordDto) {

		Result<String> r = new Result<>();
		try {
			final UserAuth user = myUserDetailsService.findUserByEmail(SecurityUtil.getUserName());
			if (!myUserDetailsService.checkIfValidOldPassword(user, passwordDto.getOldPassword())) {
				r.setCode(StringIteration.ERROR_CODE1);
				r.setMessage(StringIteration.INVALIDOLDPASSWORD);
				throw new InvalidOldPasswordException();
			}
			Result<String> result = myUserDetailsService.changeUserPassword(user, passwordDto.getNewPassword());
			if (result.getCode().equals(StringIteration.ERROR_CODE4)) {
				return result;
			}
			r.setCode(StringIteration.SUCCESS_CODE);
		} catch (Exception e) {
			r.setCode(StringIteration.ERROR_CODE1);
			logger.error(StringIteration.SPACE, e);
		}

		return r;
	}

	// User activation - verification
	@GetMapping("/resendRegistrationToken")
	public Result<String> resendRegistrationToken(final HttpServletRequest request,
			@RequestParam("token") final String existingToken) {
		Result<String> result = new Result<>();
		try {
			final VerificationToken newToken = myUserDetailsService.generateNewVerificationToken(existingToken);
			myUserDetailsService.constructResendVerificationTokenEmail(newToken.getToken(), newToken.getUser(),
					Constants.EN);
			result.setCode(StringIteration.SUCCESS_CODE);
			result.setMessage(StringIteration.SPACE);
		} catch (Exception e) {
			result.setCode(StringIteration.ERROR_CODE1);
			result.setMessage(StringIteration.SPACE);
			logger.error(StringIteration.RESENDREGISTRATIONTOKEN, e);
		}
		return result;
	}

	// Reset password
	@PostMapping("/resetPassword")
	public Result<String> resetPassword(final HttpServletRequest request,
			@RequestParam("email") final String userEmail) {
		Result<String> result = new Result<>();

		// Check rate limit
		if (!rateLimitService.isPasswordResetAllowed(userEmail)) {
			logger.warn("Password reset rate limit exceeded for email: {}", userEmail);
			result.setCode(StringIteration.ERROR_CODE1);
			result.setMessage("Too many password reset requests. Please try again later.");
			return result;
		}

		final Optional<UserAuth> user = myUserDetailsService.checkUserAuthByEmail(userEmail);
		if (user.isPresent()) {
			UserAuth u = user.get();
			final String token = UUID.randomUUID().toString();
			myUserDetailsService.createPasswordResetTokenForUser(u, token);
			rateLimitService.recordSuccess("password-reset", userEmail);
			result.setMessage(StringIteration.SPACE);
			result.setCode(StringIteration.SUCCESS_CODE);
			return result;
		} else {
			// Don't reveal if email exists, but still record failure for rate limiting
			rateLimitService.recordFailure("password-reset", userEmail);
			result.setMessage(StringIteration.EMAILNOTEXIST);
			result.setCode(StringIteration.ERROR_CODE1);
		}
		return result;
	}

	// @PostMapping("/userConfirm")
	// @ResponseBody
	// public Result<String> confirmRegistration(WebRequest request, @RequestBody @Valid PasswordDto passwordDto) {

	// 	Result<String> result = new Result<>();

	// 	try {
	// 		VerificationToken verificationToken = myUserDetailsService.getVerificationToken(passwordDto.getToken());

	// 		if (verificationToken == null) {
	// 			result.setMessage(Constants.INVALIDTOKEN);
	// 			result.setCode(StringIteration.ERROR_CODE5);
	// 			return result;
	// 		}
	// 		if (verificationToken.getStatus() != null && verificationToken.getStatus().equals(Constants.ACTIVE)) {
	// 			result.setCode(StringIteration.ERROR_CODE3);
	// 			result.setMessage(Constants.TOKENINACTIVE);
	// 			return result;
	// 		}
	// 		UserAuth user = verificationToken.getUser();

	// 		if ((Timestamp.valueOf(verificationToken.getExpiryDate()).getTime()
	// 				- Timestamp.valueOf(CommonUtil.getLocalDateTime()).getTime()) <= 0) {
	// 			verificationToken.setStatus(Constants.EXPIRED);
	// 			result.setMessage(Constants.TOKENEXPIRED);
	// 			result.setCode(StringIteration.ERROR_CODE1);
	// 			return result;
	// 		}
	// 		result = myUserDetailsService.createUserPassword(user, passwordDto.getNewPassword());
	// 		if (result.getCode().equals(StringIteration.ERROR_CODE4)) {
	// 			return result;
	// 		}
	// 		User u = userRepository.findByUserId(verificationToken.getUser().getUserId()).get();

	// 		if ((u != null) && (u.getRoleId().equals(ConfigUtil.getAssetManagerRoleId())
	// 				|| u.getRoleId().equals(ConfigUtil.getManagerRoleId())
	// 				|| u.getRoleId().equals(ConfigUtil.getEmployesRoleId()))) {
	// 			userSignUpComplete(u);
	// 			userSignUpCompleteNotify(u);
	// 		}

	// 		verificationToken.setStatus(Constants.ACTIVE);
	// 		verificationTokenRepository.save(verificationToken);
	// 		result.setMessage(Constants.SUCCESS);
	// 		result.setCode(StringIteration.SUCCESS_CODE);

	// 	} catch (Exception e) {
	// 		logger.error(e);
	// 		  result.setCode(StringIteration.ERROR_CODE1); 
    //           result.setMessage(e.getMessage()); 
	// 	}

	// 	return result;
	// }

@PostMapping("/userConfirm")
@ResponseBody
public Result<String> confirmRegistration(WebRequest request, @RequestBody @Valid PasswordDto passwordDto) {

    Result<String> result = new Result<>();

    try {
        System.err.println(">>> STEP 1: getVerificationToken");
        VerificationToken verificationToken = myUserDetailsService.getVerificationToken(passwordDto.getToken());

        if (verificationToken == null) {
            result.setMessage(Constants.INVALIDTOKEN);
            result.setCode(StringIteration.ERROR_CODE5);
            return result;
        }

        if (verificationToken.getStatus() != null && verificationToken.getStatus().equals(Constants.ACTIVE)) {
            result.setCode(StringIteration.ERROR_CODE3);
            result.setMessage(Constants.TOKENINACTIVE);
            return result;
        }

        UserAuth user = verificationToken.getUser();
        System.err.println(">>> STEP 2: user from token = " + user.getEmailId());

        if ((Timestamp.valueOf(verificationToken.getExpiryDate()).getTime()
                - Timestamp.valueOf(CommonUtil.getLocalDateTime()).getTime()) <= 0) {
            verificationToken.setStatus(Constants.EXPIRED);
            result.setMessage(Constants.TOKENEXPIRED);
            result.setCode(StringIteration.ERROR_CODE1);
            return result;
        }

        System.err.println(">>> STEP 3: createUserPassword for email = " + user.getEmailId());
        result = myUserDetailsService.createUserPassword(user, passwordDto.getNewPassword());

        if (result.getCode().equals(StringIteration.ERROR_CODE4)) {
            return result;
        }

        System.err.println(">>> STEP 4: findByUserId = " + verificationToken.getUser().getUserId());
        User u = userRepository.findByUserId(verificationToken.getUser().getUserId()).get();

        if ((u != null) && (u.getRoleId().equals(ConfigUtil.getAssetManagerRoleId())
                || u.getRoleId().equals(ConfigUtil.getManagerRoleId())
                || u.getRoleId().equals(ConfigUtil.getEmployesRoleId()))) {
            System.err.println(">>> STEP 5: userSignUpComplete");
            userSignUpComplete(u);
            System.err.println(">>> STEP 6: userSignUpCompleteNotify");
            userSignUpCompleteNotify(u);
        }

        verificationToken.setStatus(Constants.ACTIVE);
        verificationTokenRepository.save(verificationToken);
        result.setMessage(Constants.SUCCESS);
        result.setCode(StringIteration.SUCCESS_CODE);

    } catch (Exception e) {
        logger.error(e);
        result.setCode(StringIteration.ERROR_CODE1);
        result.setMessage(e.getMessage());
    }

    return result;
}

	/*
	 * 
	 * remainder mail for Incompleted onboard process to all veteran.
	 * 
	 */

	@GetMapping(value = "/login-pin")
	public Result<LoginResponse> doLoginMobile(@RequestHeader HttpHeaders request, HttpServletRequest r)
			throws PasswordExpiredException, NullPointerException {
		try {
			Result<LoginResponse> result = new Result<LoginResponse>();
			List<String> channelList = request.get(Constants.CHANNEL);
			List<String> list = request.get(Constants.AUTHORIZATION);

			// ResponseEntity<LoginResponse> result;
			if (list == null) {
				logger.error(Constants.LISTISEMPTY);
				// result = new ResponseEntity<>(HttpStatus.NOT_FOUND);
				result.setCode("1111");
				result.setMessage(Constants.LISTISEMPTY);
				return result;

			} else {
				String encodeCredential = list.get(0);
				String[] basicSplited = encodeCredential.split(StringIteration.SPACE1);
				String credential = new String(Base64.getDecoder().decode(basicSplited[1]));
				String[] tenantPin = credential.split(":");
				String[] spliteds = mobilePinService.loginpin(tenantPin[0]);
				if (spliteds.length < 2) {
					result.setCode(StringIteration.ERROR_CODE1);
					result.setMessage("Invalid user");
					return result;
				}

				// UserDetails loaded for authentication validation but not used directly
				myUserDetailsService.loadUserByUsername(spliteds[0]);

				Optional<User> userId = userRepository.findByUserId(spliteds[0]);

				if (userId.isPresent()) {
					List<UserSession> users = userSessionRepository.findByUserIdAndStatus(userId.get().getUserId(),
							Constants.LOGIN);
					if (!users.isEmpty()) {
						for (UserSession us : users) {
							us.setStatus(Constants.LOGOUT);
							userSessionRepository.save(us);
						}
					}
				}

				if (channelList == null) {
					logger.error(Constants.CHANNELLISTISEMPTY);
					// result = new ResponseEntity<>(HttpStatus.NO_CONTENT);
					result.setCode("1111");
					result.setMessage(Constants.LISTISEMPTY);
					return result;
				} else {

					String channel = channelList.get(0);
					logger.info(channel);
					String[] splited = spliteds;
					logger.info(splited);
					// UserDetails loaded for authentication validation but not used directly
					myUserDetailsService.loadUserByUsername(splited[0]);

					authenticationManager.authenticate(new UsernamePasswordAuthenticationToken(splited[0], splited[1]));

					UserAuth auth = userAuthRepository.findByUserId(splited[2]);
					if (auth != null) {
						Optional<User> user = userRepository.findById(auth.getUserId());
						if (user.isPresent()) {
							User u = user.get();
							u.setOnline(true);
							userRepository.save(u);
						}
					} else {
						logger.error(Constants.AUTHISABSENT);
					}
					String sessionId = updateUserSession(r, auth);
					Map<String, Object> m = new HashMap<>();
					m.put(SESSIONID, sessionId);
					final String token = jwtTokenUtil.createToken(m, spliteds[0]);
					LoginResponse userMapper = myUserDetailsService.findUserById(auth.getUserId());
					userMapper.setToken(token);
					result.setCode("0000");
					result.setMessage("Login Successfully");
					result.setData(userMapper);
					return result;
				}
			}
			// return result;

		} catch (BadCredentialsException e) {
			logger.error(LOGINERROR, e);
			throw new PasswordExpiredException(Constants.INCORRECTUSERNAMEORPASSWORD, e);
		} catch (PasswordExpiredException e) {
			logger.error(LOGINERROR, e);
			throw new PasswordExpiredException(e);
		} catch (DisabledException d) {
			logger.error(LOGINERROR, d);
			throw new PasswordExpiredException(StringIteration.USERHASBEENDISABLEDPLEASECONTACTADMINISTRATION, d);
		}

	}

	public void userSignUpComplete(User u) {
		EmailTemplate emailTemplate = emailTemplateService.findById("EMPLOYE_ACTIVE");
		PostgreTemplate<User> userQuery = new PostgreTemplate<>(manager, User.class);
		List<Predicate> predicates = new ArrayList<>();
		if (emailTemplate != null) {
//			predicates.add(userQuery.equalPredicate("orgId", u.getOrgId()));
			predicates.add(userQuery.equalPredicate("roleId", ConfigUtil.getAdminRoleId()));
			User user = userQuery.findSingleResult(predicates, ConditionTypes.AND);
//			mongoOperation.findOne(new Query(
//			Criteria.where("orgId").is(u.getOrgId()).and("roleId").is(ConfigUtil.getSuperAdminRoleId())),
//			User.class);
			if (user != null) {
				String[] s = { user.getEmail() };
				VelocityContext context = new VelocityContext();

				context.put("fullname", u.getFirstName() + StringIteration.SPACE + u.getLastName());
				Role role = roleRepository.findByRoleId(u.getRoleId()).get();
//				mongoOperation.findOne(new Query(Criteria.where("roleId").is(u.getRoleId())), Role.class);
				if (role != null) {
					context.put("roleName", role.getRoleName());
				}
				context.put("id", u.getUserId());
				StringWriter swOut = new StringWriter();
				String templateStr = emailTemplate.getMailTemplate();
				Velocity.evaluate(context, swOut, StringIteration.LOGTAGNAME, templateStr);
				emailService.sendEmails(s, swOut.toString(), emailTemplate.getSubject());
			}
		}
	}

	/*
	 * 
	 */
	public void userSignUpCompleteNotify(User u) {
		NotificationTemplate notificationTemplate = notificationTemplateService.findById("EMPLOYE_ACTIVE");
		PostgreTemplate<User> userQuery = new PostgreTemplate<User>(manager, User.class);
		List<Predicate> predicates = new ArrayList<Predicate>();
		//predicates.add(userQuery.equalPredicate("orgId", u.getOrgId()));
		predicates.add(userQuery.equalPredicate("roleId", ConfigUtil.getAdminRoleId()));
		User user = userQuery.findSingleResult(predicates, ConditionTypes.AND);
//		mongoOperation.findOne(
//		new Query(Criteria.where("orgId").is(u.getOrgId()).and("roleId").is(ConfigUtil.getSuperAdminRoleId())),
//		User.class);
		if (user != null) {
			VelocityContext context = new VelocityContext();
			context.put("fullname", u.getFirstName() + "" + u.getLastName());
			StringWriter swout = new StringWriter();
			String templateStr = notificationTemplate.getNotificationTemplate();
			Velocity.evaluate(context, swout, Constants.LOGTAGNAME, templateStr);
			notificationService.notifications(user.getUserId(), notificationTemplate.getSubject(), swout.toString(),
					" ");
		}

	}

	// Save password
	@PostMapping("/savePassword")
	public Result<String> savePassword(final Locale locale, @RequestBody @Valid PasswordDto passwordDto) {
		Result<String> result = new Result<>();
		PostgreTemplate<PasswordResetToken> PasswordResetTokenQuery = new PostgreTemplate<PasswordResetToken>(manager,
				PasswordResetToken.class);
		final String output = myUserDetailsService.validatePasswordResetToken(passwordDto.getToken());
		if (output != null) {
			result.setMessage(output);
			result.setCode(StringIteration.ERROR_CODE1);
			return result;
		}
		Optional<UserAuth> user = myUserDetailsService.getUserByPasswordResetToken(passwordDto.getToken());
    	if (user.isPresent()) {
        UserAuth u = user.get();
        UserAuth currentRow = userAuthRepository.findByUserId(u.getUserId());

     
        result = myUserDetailsService.changeUserPassword(currentRow, passwordDto.getNewPassword());
        if (result.getCode().equals(StringIteration.ERROR_CODE4)) {
            return result;
        }

        
        List<PasswordResetToken> verifications = PasswordResetTokenQuery
            .findByEqaulsPropertyName("token", passwordDto.getToken());
        PasswordResetToken verification = !verifications.isEmpty() ? verifications.get(0) : null;

        if (verification != null) {
            verification.setToken(null);     
            resetTokenRepository.save(verification);
        }


        VerificationToken verificationToken = 
            myUserDetailsService.getVerificationToken(passwordDto.getToken());

        if (result.getCode().equals(StringIteration.ERROR_CODE3)) {
            return result;
        }

        if (verificationToken != null) {
            verificationToken.setStatus(Constants.INACTIVE);
            verificationTokenRepository.save(verificationToken);
        }

        result.setCode(StringIteration.SUCCESS_CODE);
        result.setMessage("Success");
        return result;

    }else {
			result.setMessage(Constants.ERROR);
			result.setCode(StringIteration.ERROR_CODE1);
			return result;
		}
	}

	@GetMapping("/validate_reset_password_token")
	public Result<String> showChangePasswordPage(Locale locale, @RequestParam("token") String token) {
		Result<String> r = new Result<>();
		PostgreTemplate<PasswordResetToken> PasswordResetTokenQuery = new PostgreTemplate<PasswordResetToken>(manager,
				PasswordResetToken.class);
		// TODO: Use predicates for query building if needed
		// List<Predicate> predicates = new ArrayList<Predicate>();
		String result = myUserDetailsService.validatePasswordResetToken(token);
		if (result != null) {
			r.setCode(StringIteration.ERROR_CODE1);
			r.setMessage(result);
		}
//		predicates.add(PasswordResetTokenQuery.equalPredicates("token" , token));
		List<PasswordResetToken> verificationTokens = PasswordResetTokenQuery.findByEqaulsPropertyName("token", token);
		PasswordResetToken verificationToken = !verificationTokens.isEmpty() ? verificationTokens.get(0) : null;
//		mongoOperation.findOne(new Query(Criteria.where("token").is(token)),
//				PasswordResetToken.class);
		// if (verificationToken != null) {
		// 	if (!verificationToken.getUserAuth().isAuthEnabled()) {
		// 		r.setCode(StringIteration.ERROR_CODE3);
		// 		r.setMessage(Constants.TOKENINACTIVE);
		// 	} else if (verificationToken.getUserAuth().isAuthEnabled()
		// 			&& (Timestamp.valueOf(verificationToken.getExpiryDate()).getTime()
		// 					- Timestamp.valueOf(CommonUtil.getLocalDateTime()).getTime()) <= 0) {
		// 		r.setMessage(Constants.TOKENEXPIRED);
		// 		r.setCode(StringIteration.ERROR_CODE4);
		// 	} else {
		// 		r.setCode(StringIteration.SUCCESS_CODE);
		// 		r.setMessage(Constants.VALIDTOKEN);
		// 	}
		// }
    if (verificationToken != null) {
        long timeLeft = Timestamp.valueOf(verificationToken.getExpiryDate()).getTime()
                      - Timestamp.valueOf(CommonUtil.getLocalDateTime()).getTime();

        if (timeLeft <= 0) {
            
            r.setMessage(Constants.TOKENEXPIRED);
            r.setCode(StringIteration.ERROR_CODE4);
        } else {
      
            r.setCode(StringIteration.SUCCESS_CODE);
            r.setMessage(Constants.VALIDTOKEN);
        }

    }


		return r;

	}

	@GetMapping("/validate_user_actiation_token")
	public Result<String> validateUserActivationToken(Locale locale, @RequestParam("token") String token) {
		Result<String> result = new Result<>();
		VerificationToken verificationToken = myUserDetailsService.getVerificationToken(token);
		if (verificationToken == null) {
			result.setMessage(Constants.INVALIDTOKEN);
			result.setCode(StringIteration.ERROR_CODE1);
			return result;
		}

		// if ((Timestamp.valueOf(verificationToken.getExpiryDate()).getTime()
		// 		- Timestamp.valueOf(CommonUtil.getLocalDateTime()).getTime()) <= 0) {
		// 	if (verificationToken.getStatus().equals(Constants.INACTIVE)) {
		// 		result.setMessage(Constants.TOKENEXPIRED);
		// 		result.setCode(StringIteration.ERROR_CODE4);
		// 		return result;
		// 	}
		// }
		// if (verificationToken.getStatus().equals(Constants.ACTIVE)) {
		// 	result.setCode(StringIteration.ERROR_CODE3);
		// 	result.setMessage(Constants.TOKENINACTIVE);
		// 	return result;
		// }
   String status = verificationToken.getStatus();

    boolean isExpired = (Timestamp.valueOf(verificationToken.getExpiryDate()).getTime()
            - Timestamp.valueOf(CommonUtil.getLocalDateTime()).getTime()) <= 0;

    if (isExpired) {
        result.setMessage(Constants.TOKENEXPIRED);
        result.setCode(StringIteration.ERROR_CODE4);
        return result;
    }

    if (Constants.ACTIVE.equals(status)) {
        result.setCode(StringIteration.ERROR_CODE3);
        result.setMessage(Constants.TOKENINACTIVE);
        return result;
    }

    
        result.setCode(StringIteration.SUCCESS_CODE);
        result.setMessage(Constants.SUCCESS);
		return result;
	}

}