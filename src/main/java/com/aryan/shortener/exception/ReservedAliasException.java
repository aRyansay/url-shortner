package com.aryan.shortener.exception;

public class ReservedAliasException extends RuntimeException {
    public ReservedAliasException(String alias) {
        super("'" + alias + "' is a reserved word and cannot be used as an alias");
    }
}
