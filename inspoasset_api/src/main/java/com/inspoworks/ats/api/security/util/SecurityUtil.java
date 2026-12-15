package com.inspoworks.ats.api.security.util;

import java.util.Base64;
import java.util.Random;

import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;

import com.inspoworks.ats.api.base.constant.Constants;
import com.inspoworks.ats.api.base.constant.StringIteration; 

public class SecurityUtil {

	private SecurityUtil() {
		
	}
	/**
	 * 
	 * Auto generated password
	 * 
	 */
	public static String getAutoPassword() {
		String capitalLetter = "ABCDEFGHIJKLMNOPQRSTUVWXYZ";
		String smallLetter = "abcdefghijklmnopqrstuvwxyz";
		String number = Constants.SECURITYUTILNUMBER;
		String specialChar = "!@#$%^&*_=+-/.?<>)";

		String concWord = capitalLetter + smallLetter + number + specialChar;

		Random randPass = new Random();
		int len = 10;
		char[] password = new char[len];

		for (int i = 0; i < len; i++) {
			password[i] = concWord.charAt(randPass.nextInt(concWord.length()));
		}
		return new String(Base64.getEncoder().encode(new String(password).getBytes()));
	}

	public static String getRandomString() {

		String capitalLetter = "ABCDEFGHIJKLMNOPQRSTUVWXYZ";
		String smallLetter = "abcdefghijklmnopqrstuvwxyz";
		String number = Constants.SECURITYUTILNUMBER;

		String concWord = capitalLetter + smallLetter + number;

		Random randPass = new Random();
		int len = 10;
		char[] password = new char[len];

		for (int i = 0; i < len; i++) {
			password[i] = concWord.charAt(randPass.nextInt(concWord.length()));
		}
		return new String(password);
	}

	public static String getResetPasswordToken() {
		return SecurityUtil.getRandomString();
	}

	/**
	 * 
	 * Auto generated password
	 * 
	 */
	public static String getAutoPassCode() {
		String number =Constants.SECURITYUTILNUMBER;
		Random randPass = new Random();
		int len = 4;
		char[] password = new char[len];
		for (int i = 0; i < len; i++) {
			password[i] = number.charAt(randPass.nextInt(number.length()));
		}
		return new  String(password);
	}

	public static String getUserName() {
		Object principal = SecurityContextHolder.getContext().getAuthentication().getPrincipal();
		if (principal instanceof UserDetails) {
			return ((UserDetails) principal).getUsername();
		} else {
			return principal.toString();
			 
		}
	}
	
	
	
	
	

	
	public static String getRefferalCode() {

		
		String number = StringIteration.NUMBER;
		String concword =  number;
		Random randpass = new Random();
		int len = 6;
		char[] password = new char[len];
		for (int i = 0; i < len; i++) {
			password[i] = concword.charAt(randpass.nextInt(concword.length()));
		}
		return new String(password);
	}
	

	
}
