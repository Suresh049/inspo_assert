package com.inspoworks.ats.api.base.exception;


import java.util.LinkedHashMap;
import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.MessageSource;
import org.springframework.context.NoSuchMessageException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.mail.MailAuthenticationException;
import org.springframework.validation.BindException;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

import com.inspoworks.ats.api.base.constant.Constants;
import com.inspoworks.ats.api.base.constant.StringIteration;
import com.inspoworks.ats.api.base.model.GenericResponse;

@ControllerAdvice
public class RestResponseEntityExceptionHandler extends ResponseEntityExceptionHandler {

    @Autowired
    private MessageSource messages;

    public RestResponseEntityExceptionHandler() {
        super();
    }

    // API

    // 400
    protected ResponseEntity<Object> handleBindException(final BindException ex, final HttpHeaders headers, final HttpStatus status, final WebRequest request) {
        logger.error(Constants.STATUSCODE400, ex);
        final BindingResult result = ex.getBindingResult();
        final GenericResponse bodyOfResponse = new GenericResponse(result.getAllErrors(), StringIteration.INVALID + result.getObjectName());
        return handleExceptionInternal(ex, bodyOfResponse, new HttpHeaders(), HttpStatus.BAD_REQUEST, request);
    }

    protected ResponseEntity<Object> handleMethodArgumentNotValid(final MethodArgumentNotValidException ex, final HttpHeaders headers, final HttpStatus status, final WebRequest request) {
        logger.error(Constants.STATUSCODE400, ex);
        final BindingResult result = ex.getBindingResult();
        final GenericResponse bodyOfResponse = new GenericResponse(result.getAllErrors(), StringIteration.INVALID + result.getObjectName());
        return handleExceptionInternal(ex, bodyOfResponse, new HttpHeaders(), HttpStatus.BAD_REQUEST, request);
    }

    @ExceptionHandler({ InvalidOldPasswordException.class })
    public ResponseEntity<Object> handleInvalidOldPassword(final RuntimeException ex, final WebRequest request) {
        logger.error(Constants.STATUSCODE400, ex);
        final GenericResponse bodyOfResponse = new GenericResponse(messages.getMessage(StringIteration.MESSAGEINVALIDOLDPASSWORD, null, request.getLocale()), StringIteration.INVALIDOLDPASSWORD);
        return handleExceptionInternal(ex, bodyOfResponse, new HttpHeaders(), HttpStatus.BAD_REQUEST, request);
    }

    @ExceptionHandler({ ReCaptchaInvalidException.class })
    public ResponseEntity<Object> handleReCaptchaInvalid(final RuntimeException ex, final WebRequest request) {
        logger.error(Constants.STATUSCODE400, ex);
        final GenericResponse bodyOfResponse = new GenericResponse(messages.getMessage(StringIteration.MESSAGEINVALIDRECAPTCHA, null, request.getLocale()), StringIteration.INVALIDRECAPTCHA);
        return handleExceptionInternal(ex, bodyOfResponse, new HttpHeaders(), HttpStatus.BAD_REQUEST, request);
    }

    // 404
    @ExceptionHandler({ UserNotFoundException.class })
    public ResponseEntity<Object> handleUserNotFound(final RuntimeException ex, final WebRequest request) {
        logger.error(Constants.STATUSCODE404, ex);
        final GenericResponse bodyOfResponse = new GenericResponse(messages.getMessage(StringIteration.MESSAGEUSERNOTFOUND, null, request.getLocale()), StringIteration.USERNOTFOUND);
        return handleExceptionInternal(ex, bodyOfResponse, new HttpHeaders(), HttpStatus.NOT_FOUND, request);
    }

    // 409
    @ExceptionHandler({ UserAlreadyExistException.class })
    public ResponseEntity<Object> handleUserAlreadyExist(final RuntimeException ex, final WebRequest request) {
        logger.error(Constants.STATUSCODE409, ex);
        final GenericResponse bodyOfResponse = new GenericResponse(messages.getMessage(StringIteration.MESSAGEREGERROR, null, request.getLocale()),StringIteration.USERALREADYEXIST);
        return handleExceptionInternal(ex, bodyOfResponse, new HttpHeaders(), HttpStatus.CONFLICT, request);
    }

    // 500
    @ExceptionHandler({ MailAuthenticationException.class })
    public ResponseEntity<Object> handleMail(final RuntimeException ex, final WebRequest request) {
        logger.error(Constants.STATUSCODE500, ex);
        final GenericResponse bodyOfResponse = new GenericResponse(messages.getMessage(StringIteration.MESSAGEEMAILCONFIGERROR, null, request.getLocale()), StringIteration.MAILERROR);
        return new ResponseEntity<>(bodyOfResponse, new HttpHeaders(), HttpStatus.INTERNAL_SERVER_ERROR);
    }

    @ExceptionHandler({ ReCaptchaUnavailableException.class })
    public ResponseEntity<Object> handleReCaptchaUnavailable(final RuntimeException ex, final WebRequest request) {
        logger.error(Constants.STATUSCODE500, ex);
        final GenericResponse bodyOfResponse = new GenericResponse(messages.getMessage(StringIteration.MESSAGEUNAVAILABLERECAPTCHA, null, request.getLocale()), StringIteration.INVALIDRECAPTCHA);
        return handleExceptionInternal(ex, bodyOfResponse, new HttpHeaders(), HttpStatus.INTERNAL_SERVER_ERROR, request);
    }

    // @ExceptionHandler({ Exception.class })
    // public ResponseEntity<Object> handleInternal(final RuntimeException ex, final WebRequest request) {
    //     logger.error(Constants.STATUSCODE500, ex);
    //     final GenericResponse bodyOfResponse = new GenericResponse(messages.getMessage(StringIteration.MESSAGEERROR, null, request.getLocale()),StringIteration.INTERNALERROR);
    //     return new ResponseEntity<>(bodyOfResponse, new HttpHeaders(), HttpStatus.INTERNAL_SERVER_ERROR);
    // }
@ExceptionHandler({ Exception.class })
public ResponseEntity<Object> handleInternal(final RuntimeException ex, final WebRequest request) {
    logger.error(Constants.STATUSCODE500, ex);
    
    String message;
    try {
        message = messages.getMessage(StringIteration.MESSAGEERROR, null, request.getLocale());
    } catch (NoSuchMessageException e) {
        message = "An internal error occurred. Please try again.";
    }
    
    final GenericResponse bodyOfResponse = new GenericResponse(message, StringIteration.INTERNALERROR);
    return new ResponseEntity<>(bodyOfResponse, new HttpHeaders(), HttpStatus.INTERNAL_SERVER_ERROR);
}

@ExceptionHandler(DuplicateAssetException.class)
public ResponseEntity<Map<String, Object>> handleDuplicateAsset(
        DuplicateAssetException ex, WebRequest request) {

    Map<String, Object> body = new LinkedHashMap<>();
    body.put("error", "DuplicateAssetError");
    body.put("message", "Import failed. Duplicate assets found. No records were saved.");

    if (!ex.getDuplicateSerials().isEmpty()) {
        body.put("duplicateSerialNumbers", ex.getDuplicateSerials());
    }
    if (!ex.getDuplicateNames().isEmpty()) {
        body.put("duplicateAssetNames", ex.getDuplicateNames());
    }

    return ResponseEntity.status(HttpStatus.CONFLICT).body(body); 
}

@ExceptionHandler(DuplicateSpareException.class)
public ResponseEntity<Map<String, Object>> handleDuplicateSpare(
        DuplicateSpareException ex, WebRequest request) {

    Map<String, Object> body = new LinkedHashMap<>();
    body.put("error", "DuplicateSpareError");
    body.put("message", "Import failed. Duplicate spare parts found. No records were saved.");
    body.put("duplicates", ex.getDuplicates());

    return ResponseEntity.status(HttpStatus.CONFLICT).body(body); 
}

@ExceptionHandler(DuplicateVendorServiceException.class)
public ResponseEntity<Map<String, Object>> handleDuplicateVendorService(
        DuplicateVendorServiceException ex, WebRequest request) {

    Map<String, Object> body = new LinkedHashMap<>();
    body.put("error", "DuplicateVendorServiceError");
    body.put("message", "Import failed. Duplicate vendor services found. No records were saved.");
    body.put("duplicates", ex.getDuplicates());

    return ResponseEntity.status(HttpStatus.CONFLICT).body(body); 
}
}
