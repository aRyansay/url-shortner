package com.aryan.shortener.exception;

public class LinkExpiredException extends RuntimeException {
    public LinkExpiredException(String shortCode) {
        super("Link '" + shortCode + "' has expired");
    }
}
