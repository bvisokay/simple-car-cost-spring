package com.simplecarcost.cost.web;

import org.springframework.http.HttpStatus;

/// A problem with one request field that bean validation cannot detect.
public class InvalidFieldException extends RuntimeException {
    final HttpStatus status;
    final String field;

    public InvalidFieldException(HttpStatus status, String field, String message) {
        super(message);
        this.status = status;
        this.field = field;
    }
}
