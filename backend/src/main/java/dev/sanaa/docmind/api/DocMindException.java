package dev.sanaa.docmind.api;

import org.springframework.http.HttpStatus;

public class DocMindException extends RuntimeException {

    private final HttpStatus status;

    public DocMindException(HttpStatus status, String message) {
        super(message);
        this.status = status;
    }

    public HttpStatus status() {
        return status;
    }
}
