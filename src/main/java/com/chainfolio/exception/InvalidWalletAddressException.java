package com.chainfolio.exception;

public class InvalidWalletAddressException extends RuntimeException {

    public InvalidWalletAddressException(String message) {
        super(message);
    }
}
