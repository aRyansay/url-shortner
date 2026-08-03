package com.aryan.shortener.exception;

public class AliasAlreadyExistsException extends RuntimeException {
    public AliasAlreadyExistsException(String alias) {
        super("Alias '" + alias + "' is already taken");
    }
}
