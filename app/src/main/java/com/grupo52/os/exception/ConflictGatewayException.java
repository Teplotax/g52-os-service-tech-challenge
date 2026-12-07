package com.grupo52.os.exception;

public class ConflictGatewayException extends GatewayException {

    public ConflictGatewayException(String message) {
        super(message, 409);
    }
}
