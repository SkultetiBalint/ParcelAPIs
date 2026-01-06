package org.example.exception;

import org.example.models.dto.ErrorResponseDTO;
import org.example.models.enums.OwnStatusCodeEnum;
import org.springframework.http.HttpStatus;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.*;

@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(NotFoundException.class)
    @ResponseStatus(HttpStatus.NOT_FOUND)
    public ErrorResponseDTO handleNotFound(NotFoundException ex) {
        return buildError(HttpStatus.NOT_FOUND, ex.getErrorCode(), ex.getMessage());
    }

    @ExceptionHandler(BadRequestException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public ErrorResponseDTO handleBadRequest(BadRequestException ex) {
        return buildError(HttpStatus.BAD_REQUEST, ex.getErrorCode(), ex.getMessage());
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public ErrorResponseDTO handleValidation(MethodArgumentNotValidException ex) {

        String message = ex.getBindingResult()
                .getFieldErrors()
                .stream()
                .findFirst()
                .map(FieldError::getDefaultMessage)
                .orElse("Validation error");

        return buildError(HttpStatus.BAD_REQUEST, OwnStatusCodeEnum.VALIDATION_ERROR, message);
    }

    @ExceptionHandler(Exception.class)
    @ResponseStatus(HttpStatus.INTERNAL_SERVER_ERROR)
    public ErrorResponseDTO handleOther(Exception ex) {
        return buildError(
                HttpStatus.INTERNAL_SERVER_ERROR,
                OwnStatusCodeEnum.INTERNAL_ERROR,
                ex.getMessage()
        );
    }

    private ErrorResponseDTO buildError(HttpStatus status, OwnStatusCodeEnum errorCode, String message) {
        ErrorResponseDTO error = new ErrorResponseDTO();
        error.setHttpStatusCode(status.value());
        error.setOwnStatusCode(errorCode.getCode());
        error.setMessage(message);
        return error;
    }
}
