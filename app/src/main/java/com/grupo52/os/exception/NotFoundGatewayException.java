package com.grupo52.os.exception;

public class NotFoundGatewayException extends GatewayException {

    public NotFoundGatewayException(String message) {
        super(message, 404);
    }
}
