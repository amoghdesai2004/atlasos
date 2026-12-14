
package com.atlasos.common.exception;

import com.atlasos.task.exception.TaskWorkflowException;

import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

import java.time.Instant;

@RestControllerAdvice
public class GlobalExceptionHandler {

    // HANDLE DUPLICATE RESOURCE
    @ResponseStatus(HttpStatus.CONFLICT)
    @ExceptionHandler(DuplicateResourceException.class)
    public ApiError handleDuplicateResourceException(
            DuplicateResourceException exception) {

        return new ApiError(
                HttpStatus.CONFLICT.value(),
                exception.getMessage(),
                Instant.now()
        );
    }

    // HANDLE VALIDATION ERRORS
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ApiError handleValidationException(
            MethodArgumentNotValidException exception) {

        String message = exception.getBindingResult()
                .getFieldErrors()
                .stream()
                .findFirst()
                .map(error -> error.getDefaultMessage())
                .orElse("Invalid request");

        return new ApiError(
                HttpStatus.BAD_REQUEST.value(),
                message,
                Instant.now()
        );
    }

    // HANDLE RESOURCE NOT FOUND
    @ResponseStatus(HttpStatus.NOT_FOUND)
    @ExceptionHandler(ResourceNotFoundException.class)
    public ApiError handleResourceNotFoundException(
            ResourceNotFoundException exception) {

        return new ApiError(
                HttpStatus.NOT_FOUND.value(),
                exception.getMessage(),
                Instant.now()
        );
    }

    // HANDLE ACCESS DENIED (403 FORBIDDEN)
    @ResponseStatus(HttpStatus.FORBIDDEN)
    @ExceptionHandler(AccessDeniedException.class)
    public ApiError handleAccessDeniedException(
            AccessDeniedException exception) {

        return new ApiError(
                HttpStatus.FORBIDDEN.value(),
                "You do not have permission to access this resource",
                Instant.now()
        );
    }

    // HANDLE INVALID TASK WORKFLOW
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    @ExceptionHandler(TaskWorkflowException.class)
    public ApiError handleTaskWorkflowException(
            TaskWorkflowException exception) {

        return new ApiError(
                HttpStatus.BAD_REQUEST.value(),
                exception.getMessage(),
                Instant.now()
        );
    }

    // HANDLE INVALID PARAMETER TYPES
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ApiError handleTypeMismatch(
            MethodArgumentTypeMismatchException exception) {

        return new ApiError(
                HttpStatus.BAD_REQUEST.value(),
                "Invalid parameter value",
                Instant.now()
        );
    }

    // HANDLE OTHER UNEXPECTED ERRORS
    @ResponseStatus(HttpStatus.INTERNAL_SERVER_ERROR)
    @ExceptionHandler(Exception.class)
    public ApiError handleGenericException(Exception exception) {

        return new ApiError(
                HttpStatus.INTERNAL_SERVER_ERROR.value(),
                "An unexpected error occurred",
                Instant.now()
        );
    }
}
