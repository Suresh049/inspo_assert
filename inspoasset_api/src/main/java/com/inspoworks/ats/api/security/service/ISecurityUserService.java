package com.inspoworks.ats.api.security.service;

public interface ISecurityUserService {

    String validatePasswordResetToken(String token);

}
