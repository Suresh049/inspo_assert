package com.inspoworks.ats.api.security.filter;

import java.io.IOException;
import java.util.Map;
import java.util.concurrent.TimeUnit;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import com.inspoworks.ats.api.base.constant.Constants;
import com.inspoworks.ats.api.base.util.CommonUtil;
import com.inspoworks.ats.api.base.util.ConfigUtil;
import com.inspoworks.ats.api.security.model.UserSession;
import com.inspoworks.ats.api.security.repository.UserSessionRepository;
import com.inspoworks.ats.api.security.service.UserService;
import com.inspoworks.ats.api.security.util.JwtUtil;

import io.jsonwebtoken.ExpiredJwtException;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

@Component
public class JwtRequestFilter extends OncePerRequestFilter {

	@Autowired
	private UserService myUserDetailsService;
	
	@Autowired
	private UserSessionRepository userSessionRepository;

	@Autowired
	private JwtUtil jwtUtil;

	@Value("${config.path:}")
	private String webConfigPath;

	@Value("${mobile.path:}")
	private String mobileConfigPath;

	@Override
	protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
			throws ServletException, IOException {
		final String authorizationHeader = request.getHeader(Constants.AUTHORIZATION);
		final String channel = request.getHeader("Channel");
		
		if(channel!=null && channel.equalsIgnoreCase("MOBILE")) {
				if (mobileConfigPath != null && !mobileConfigPath.isBlank()) {
					ConfigUtil.setConfig(mobileConfigPath);
				}
		}
		else {
			if (webConfigPath != null && !webConfigPath.isBlank()) {
				ConfigUtil.setConfig(webConfigPath);
			}
		}



		String username = null;
		String jwt = null;
	
		if (authorizationHeader != null && authorizationHeader.startsWith(Constants.BEARER)) {
			jwt = authorizationHeader.substring(7);
			try {			
    username = jwtUtil.extractUserName(jwt);
} catch (ExpiredJwtException e) {
    response.setStatus(HttpServletResponse.SC_GATEWAY_TIMEOUT);
    logger.error(Constants.JWTREQUESTFILTER, e);
} catch (io.jsonwebtoken.MalformedJwtException e) { 
    logger.warn("Malformed JWT token, skipping: " + e.getMessage());
} catch (Exception e) {
    logger.warn("JWT processing error: " + e.getMessage());
}
		}
		
		
		
		if (username != null && SecurityContextHolder.getContext().getAuthentication() == null) {
			 
			UserDetails userDetails = this.myUserDetailsService.loadUserByUsername(username);
			  
			if (Boolean.TRUE.equals(jwtUtil.validateToken(jwt, userDetails))) {
				UsernamePasswordAuthenticationToken usernamePasswordAuthenticationToken = new UsernamePasswordAuthenticationToken(
						userDetails, null, userDetails.getAuthorities());
				usernamePasswordAuthenticationToken
						.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));
				
				Map<?, ?> u = jwtUtil.extractAllClaims(jwt);
				String sessionId = (String) u.get(Constants.SESSIONID);

				UserSession userSession = userSessionRepository.findBySessionId(sessionId); 
				
				if (userSession == null) {
					response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
					return;
				}

				long minutes = CommonUtil.getDateDiff(userSession.getLastUpdatedOn(), CommonUtil.getLocalDateTime(userSession.getCreatedBy()), TimeUnit.MINUTES);
				
				if (minutes > ConfigUtil.getSessionTimeout()) {
					logger.error(Constants.SESSIONEXPIRED);
					userSession.setStatus(Constants.EXPIRED); 
					userSessionRepository.save(userSession);
					response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
					return;
				}

				userSession.setLastUpdatedOn(CommonUtil.getLocalDateTime(userSession.getCreatedBy()));
				userSessionRepository.save(userSession);

				SecurityContextHolder.getContext().setAuthentication(usernamePasswordAuthenticationToken);
			}
		}
		chain.doFilter(request, response);
	}
	
	
	

}
