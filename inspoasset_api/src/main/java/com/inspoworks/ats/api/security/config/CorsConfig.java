package com.inspoworks.ats.api.security.config;

import java.util.Arrays;
import java.util.List;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

@Configuration
public class CorsConfig {

	@Value("${app.cors.allowed-origins:http://localhost:4200,http://192.168.1.116:3010, http://46.62.165.105:8080}")
	private String allowedOrigins;

	@Value("${app.cors.allowed-methods:GET,POST,PUT,PATCH,DELETE,OPTIONS}")
	private String allowedMethods;

	@Value("${app.cors.allowed-headers:*}")
	private String allowedHeaders;

	@Value("${app.cors.allow-credentials:true}")
	private boolean allowCredentials;

	@Bean
	public CorsConfigurationSource corsConfigurationSource() {
		CorsConfiguration configuration = new CorsConfiguration();
		configuration.setAllowedOrigins(splitAndTrim(allowedOrigins));
		configuration.setAllowedMethods(splitAndTrim(allowedMethods));
		configuration.setAllowedHeaders(splitAndTrim(allowedHeaders));
		configuration.setAllowCredentials(allowCredentials);
		configuration.setMaxAge(3600L);

		UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
		source.registerCorsConfiguration("/**", configuration);
		return source;
	}

	private List<String> splitAndTrim(String value) {
		return Arrays.stream(value.split(","))
				.map(String::trim)
				.filter(s -> !s.isEmpty())
				.toList();
	}
}
