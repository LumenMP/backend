package dev.lumenmp.backend.exception;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
public final class GlobalExceptionHandler {

    @ExceptionHandler(APIException.class)
    public ResponseEntity<APIExceptionResponseModel> handleException(final APIException exception) {
        final APIException.ErrorCode code = exception.getCode();
        final var responseModel = new APIExceptionResponseModel(code, exception.getMessage());
        return ResponseEntity.status(code.getStatus()).body(responseModel);
    }

    public record APIExceptionResponseModel(APIException.ErrorCode code, String message) {}
}
