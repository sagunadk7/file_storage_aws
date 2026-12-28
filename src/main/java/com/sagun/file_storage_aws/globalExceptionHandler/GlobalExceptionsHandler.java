package com.sagun.file_storage_aws.globalExceptionHandler;



import com.sagun.file_storage_aws.dto.response.ErrorResponse;
import com.sagun.file_storage_aws.exception.*;
import jakarta.persistence.OptimisticLockException;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import software.amazon.awssdk.services.s3.model.S3Exception;

import java.nio.file.AccessDeniedException;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;

@RestControllerAdvice
public class GlobalExceptionsHandler {

    @ExceptionHandler(MethodArgumentNotValidException.class)
    ResponseEntity<Map<String , Object>> handleValidationException(MethodArgumentNotValidException exception){
        Map<String, String> fieldErrors = new LinkedHashMap<>();
        for(FieldError error: exception.getBindingResult().getFieldErrors()){
            fieldErrors.putIfAbsent(error.getField(), error.getDefaultMessage());
        }
        Map<String, Object> responseBody = new LinkedHashMap<>();
        responseBody.put("timeStamp", Instant.now());
        responseBody.put("status",HttpStatus.BAD_REQUEST.value());
        responseBody.put("errors",fieldErrors);
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(responseBody);
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    ProblemDetail handleNullBody(HttpMessageNotReadableException exception){
        String message = (exception.getMessage() != null && exception.getMessage().startsWith("Required request body is missing"))
                ? "Request body is required and cannot be empty"
                : "Malformed JSON request";
        return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST,message);
    }

    public ResponseEntity<ErrorResponse> handleGeneric(Exception ex, HttpServletRequest request){
        return build(HttpStatus.INTERNAL_SERVER_ERROR,"unexpected error",request);
    }

    @ExceptionHandler(BadCredentialsException.class)
    ResponseEntity<Map<String, Object>> handleBadCredentials(BadCredentialsException exception){

        LinkedHashMap<String, Object> responseBody = new LinkedHashMap<>();

        responseBody.put("timestamp",Instant.now());
        responseBody.put("status",HttpStatus.UNAUTHORIZED.value());
        responseBody.put("error","Unauthorized");
        responseBody.put("message",exception.getMessage());

        return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(responseBody);

    }

    @ExceptionHandler(IllegalArgumentException.class)
    ProblemDetail handleIllegalArgument(IllegalArgumentException exception){
        return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, exception.getMessage());
    }

    @ExceptionHandler(AccessDeniedException.class)
    ProblemDetail handleAccessDeniedArgument(AccessDeniedException exception){
        return ProblemDetail.forStatusAndDetail(HttpStatus.FORBIDDEN, exception.getMessage());
    }

    @ExceptionHandler(ForbiddenAccessException.class)
    public ResponseEntity<ErrorResponse> handleForbidden(ForbiddenAccessException ex, HttpServletRequest req) {
        return build(HttpStatus.FORBIDDEN, ex.getMessage(), req);
    }

    @ExceptionHandler(ResourceNotFoundException.class)
    public ResponseEntity<ErrorResponse> handleNotFound(ResourceNotFoundException ex, HttpServletRequest req) {
        return build(HttpStatus.NOT_FOUND, ex.getMessage(), req);
    }

    @ExceptionHandler(DuplicateFolderException.class)
    public ResponseEntity<ErrorResponse> handleDuplicate(DuplicateFolderException ex, HttpServletRequest req) {
        return build(HttpStatus.CONFLICT, ex.getMessage(), req);
    }

    @ExceptionHandler(DuplicateFileException.class)
    public ResponseEntity<ErrorResponse> handleDuplicate(DuplicateFileException  ex, HttpServletRequest req) {
        return build(HttpStatus.CONFLICT, ex.getMessage(), req);
    }

    @ExceptionHandler(OptimisticLockException.class)
    public ResponseEntity<ErrorResponse> handleOptimisticLock(OptimisticLockException exception, HttpServletRequest request){
        return  build(HttpStatus.CONFLICT,"Folder was modified by another request, retry",request);
    }

    @ExceptionHandler(QuotaExceededException.class)
    public ResponseEntity<ErrorResponse> handleQuotaExceeded(QuotaExceededException exception, HttpServletRequest request){
        return  build(HttpStatus.FORBIDDEN, exception.getMessage(), request);
    }

    @ExceptionHandler(S3Exception.class)
    public ResponseEntity<ErrorResponse> handleS3Exception(S3Exception exception, HttpServletRequest request){
        return  build(HttpStatus.BAD_REQUEST, exception.getMessage(), request);
    }

    @ExceptionHandler(IllegalStateException.class)
    public ResponseEntity<ErrorResponse> handleIllegalStateException(IllegalStateException exception, HttpServletRequest request){
        return  build(HttpStatus.BAD_REQUEST, exception.getMessage(), request);
    }

    private ResponseEntity<ErrorResponse> build(HttpStatus status, String message, HttpServletRequest request){
        ErrorResponse body = new ErrorResponse(
                Instant.now(),
                status.value(),
                status.getReasonPhrase(),
                message,
                request.getRequestURI()
        );
        return ResponseEntity.status(status).body(body);
    }



}