package com.grupo52.os.exception;

import lombok.Getter;

@Getter
public class GatewayException extends Exception {

    private final int status;

    public GatewayException(String message, int status) {
        super(message);
        this.status = status;
    }

    public GatewayException(String message, Throwable cause) {
        super(message, cause);
        this.status = 502;
    }
}
