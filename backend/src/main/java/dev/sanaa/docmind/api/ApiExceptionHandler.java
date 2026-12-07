package dev.sanaa.docmind.api;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.multipart.support.MissingServletRequestPartException;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.multipart.MultipartException;

import java.util.Map;

@RestControllerAdvice
public class ApiExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(ApiExceptionHandler.class);

    @ExceptionHandler(DocMindException.class)
    ResponseEntity<Map<String, String>> handle(DocMindException exception) {
        return ResponseEntity.status(exception.status()).body(Map.of("message", exception.getMessage()));
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    ResponseEntity<Map<String, String>> handle(MethodArgumentNotValidException exception) {
        String message = exception.getBindingResult().getFieldErrors().stream()
                .findFirst()
                .map(error -> error.getField() + " " + error.getDefaultMessage())
                .orElse("Request is not valid.");
        return ResponseEntity.badRequest().body(Map.of("message", message));
    }

    @ExceptionHandler({MissingServletRequestPartException.class, MultipartException.class})
    ResponseEntity<Map<String, String>> handleUpload(Exception exception) {
        if (exception instanceof MaxUploadSizeExceededException || causedBySize(exception)) {
            return ResponseEntity.badRequest().body(Map.of("message", "Files must be 10 MB or smaller."));
        }
        return ResponseEntity.badRequest().body(Map.of("message", "Choose a file to upload."));
    }

    @ExceptionHandler(MaxUploadSizeExceededException.class)
    ResponseEntity<Map<String, String>> handleSize() {
        return ResponseEntity.badRequest().body(Map.of("message", "Files must be 10 MB or smaller."));
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    ResponseEntity<Map<String, String>> handleUnreadable() {
        return ResponseEntity.badRequest().body(Map.of("message", "Request body is not valid JSON."));
    }

    @ExceptionHandler(Exception.class)
    ResponseEntity<Map<String, String>> handle(Exception exception) {
        log.error("Unhandled request error", exception);
        return ResponseEntity.internalServerError().body(Map.of("message", "Something went wrong. See server logs."));
    }

    private static boolean causedBySize(Throwable exception) {
        Throwable current = exception;
        while (current != null) {
            if (current instanceof MaxUploadSizeExceededException) {
                return true;
            }
            current = current.getCause();
        }
        return false;
    }
}
