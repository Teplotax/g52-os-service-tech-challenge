package com.grupo52.os.exception;

import lombok.Getter;

@Getter
public class ValidationException extends Exception {

    private final int status = 422;

    public ValidationException(String message) {
        super(message);
    }
}
