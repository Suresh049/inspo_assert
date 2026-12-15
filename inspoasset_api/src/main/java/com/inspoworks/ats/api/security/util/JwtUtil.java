package com.inspoworks.ats.api.security.util;

import java.util.Date;
import java.util.HashMap;
import java.util.Map;
import java.util.function.Function;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Service;
import org.springframework.util.Assert;
import org.springframework.util.StringUtils;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.SignatureAlgorithm;
import jakarta.annotation.PostConstruct;
import io.jsonwebtoken.ExpiredJwtException;

@Service
public class JwtUtil {
	/**
	 * Do NOT hardcode secrets in code. Configure via env var / application properties.
	 * See: application.properties -> jwt.secret, jwt.expiration.minutes
	 */
	@Value("${jwt.secret:}")
	private String secretKey;

	@Value("${jwt.expiration.minutes:600}")
	private long expirationMinutes;

	@Value("${jwt.refresh.secret:}")
	private String refreshSecretKey;

	@Value("${jwt.refresh.expiration.minutes:10080}")
	private long refreshExpirationMinutes;

	@PostConstruct
	public void validateConfig() {
		Assert.hasText(secretKey, "jwt.secret must be set (externalize via env/properties)");
		if (!StringUtils.hasText(refreshSecretKey)) {
			refreshSecretKey = secretKey;
		}
	}
	
	// TODO: Use repository if needed for user validation
	// @Autowired
	// private UserRepository repository;

	public String extractUserName(String token) {
		return extractClaim(token, Claims::getSubject);
	}
	
	

	public Date extractExpiration(String token) {
		return extractClaim(token, Claims::getExpiration);
	}

	public <T> T extractClaim(String token, Function<Claims, T> claimsResolver) {
		final Claims claims = extractAllClaims(token);
		return claimsResolver.apply(claims);
	}

	public Claims extractAllClaims(String token) {
		return parseClaims(token, secretKey);
	}

	public Claims extractRefreshClaims(String token) {
		return parseClaims(token, refreshSecretKey);
	}

	private Claims parseClaims(String token, String key) {
		return Jwts.parser().setSigningKey(key).parseClaimsJws(token).getBody();
	}

	public Boolean isTokenExpired(String token) {
		return extractExpiration(token).before(new Date());
	}

	public String generateToken(UserDetails userDetails) {
		Map<String, Object> claims = new HashMap<>();
		return createAccessToken(claims, userDetails.getUsername());
	}
	
	public String generateToken(String userDetails) {
		Map<String, Object> claims = new HashMap<>();
		return createAccessToken(claims, userDetails);
	}

	public String createToken(Map<String, Object> claims, String subject) {
		return createAccessToken(claims, subject);
	}

	public String createAccessToken(Map<String, Object> claims, String subject) {
		// User lookup may be needed for validation, but not used in token creation
		// User user = repository.findByEmail(subject);
		
		return Jwts.builder().setClaims(claims).setSubject(subject).setIssuedAt(new Date(System.currentTimeMillis()))
				.setExpiration(new Date(System.currentTimeMillis() + 1000L * 60L * expirationMinutes))
				.signWith(SignatureAlgorithm.HS256, secretKey).compact();
	}


public String createTokenWithExpiry(Map<String, Object> claims, String subject, long expiryMillis) {
    return Jwts.builder()
            .setClaims(claims)
            .setSubject(subject)
            .setIssuedAt(new Date(System.currentTimeMillis()))
            .setExpiration(new Date(System.currentTimeMillis() + expiryMillis))
            .signWith(SignatureAlgorithm.HS256, secretKey)
            .compact();
}
	public String createRefreshToken(Map<String, Object> claims, String subject) {
		return Jwts.builder().setClaims(claims).setSubject(subject).setIssuedAt(new Date(System.currentTimeMillis()))
				.setExpiration(new Date(System.currentTimeMillis() + 1000L * 60L * refreshExpirationMinutes))
				.signWith(SignatureAlgorithm.HS256, refreshSecretKey).compact();
	}

	public Boolean validateToken(String token, UserDetails userDetails) {
		return validateAccessToken(token, userDetails);
	}

	public Boolean validateAccessToken(String token, UserDetails userDetails) {
		final String username = extractUserName(token);
		return (username.equals(userDetails.getUsername()) && !isTokenExpired(token));
	}

	public Boolean validateRefreshToken(String token, String username) {
		final String subject = extractRefreshClaims(token).getSubject();
		return (username.equals(subject) && !isRefreshTokenExpired(token));
	}

	public Boolean isRefreshTokenExpired(String token) {
		return extractRefreshClaims(token).getExpiration().before(new Date());
	}



public Claims extractAllClaimsIgnoreExpiry(String token) {
    try {
        return Jwts.parser()
                .setSigningKey(secretKey)  
                .parseClaimsJws(token)
                .getBody();
    } catch (ExpiredJwtException e) {
        return e.getClaims();
    }
}

	
}
