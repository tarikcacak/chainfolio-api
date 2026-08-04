package com.chainfolio.exception;

public class RpcTimeoutException extends BlockchainException {

    public RpcTimeoutException(String message, Throwable cause) {
        super(message, cause);
    }
}
