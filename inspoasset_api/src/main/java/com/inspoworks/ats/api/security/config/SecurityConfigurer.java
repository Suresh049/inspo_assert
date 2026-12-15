package com.inspoworks.ats.api.security.config;

import static org.springframework.security.config.http.SessionCreationPolicy.STATELESS;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.AuthenticationProvider;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;

import com.inspoworks.ats.api.security.filter.JwtRequestFilter;
import com.inspoworks.ats.api.security.service.UserService;

@Configuration
@EnableWebSecurity
public class SecurityConfigurer {

    private final JwtRequestFilter jwtAuthenticationFilter;
    private final UserService userService;
    private final CorsConfigurationSource corsConfigurationSource;
    private final boolean swaggerEnabled;
    private final PasswordEncoder passwordEncoder;

    public SecurityConfigurer(JwtRequestFilter jwtAuthenticationFilter, UserService userService,
            CorsConfigurationSource corsConfigurationSource,
            @Value("${app.swagger.enabled:true}") boolean swaggerEnabled,
            PasswordEncoder passwordEncoder) {
        this.jwtAuthenticationFilter = jwtAuthenticationFilter;
        this.userService = userService;
        this.corsConfigurationSource = corsConfigurationSource;
        this.swaggerEnabled = swaggerEnabled;
        this.passwordEncoder = passwordEncoder;
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http.csrf(AbstractHttpConfigurer::disable)
                .cors(cors -> cors.configurationSource(corsConfigurationSource))
                .authorizeHttpRequests(
                        request ->
                        request
                            .requestMatchers(
                                "/savePassword",
                                "/login",
                                "/register",
                                "/userConfirm",
                                "/validate-otp",
                                "/generate-otp",
                                "/validate_user_actiation_token", 
                                "/resendRegistrationToken",
                                "/resetPassword",
                                "/validate_reset_password_token",
                                "/check-user-exist/**",
                                "/recent-user-activation-link/**",
                                "/recent-recent-password-link/**",
                                "/recent-user-otp/**",
                                "/hello",
                                "/rest/api/v1/inspection/**",
                                // ✅ WebSocket / STOMP / SockJS
                                "/socket/**",
                                "/topic/**",
                                "/app/**"
                            ).permitAll()
                            .requestMatchers("/rest/api/v1/insurance/page").permitAll()
                            .requestMatchers("/rest/api/v1/site/fileReader/**").permitAll()
                            .requestMatchers("/rest/api/v1/public/**").permitAll()
                            .requestMatchers("/rest/api/v1/insuranceDocuments/**").permitAll()
                            .requestMatchers(swaggerEnabled ? new String[] {
                                    "/swagger-ui/**",
                                    "/swagger-resources/**",
                                    "/v3/api-docs/**",
                                    "/v2/api-docs"
                            } : new String[]{}).permitAll()
                            .anyRequest().authenticated())
                .sessionManagement(manager -> manager.sessionCreationPolicy(STATELESS))
                .authenticationProvider(authenticationProvider())
                .addFilterBefore(jwtAuthenticationFilter, UsernamePasswordAuthenticationFilter.class);
        return http.build();
    }

    @Bean
    public AuthenticationProvider authenticationProvider() {
        DaoAuthenticationProvider authProvider = new DaoAuthenticationProvider();
        authProvider.setUserDetailsService(userService);
        authProvider.setPasswordEncoder(passwordEncoder);
        return authProvider;
    }

    @Bean
    public AuthenticationManager authenticationManager(AuthenticationConfiguration config) throws Exception {
        return config.getAuthenticationManager();
    }
}