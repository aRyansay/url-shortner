package com.aryan.shortener.exception;

public class LinkNotFoundException extends RuntimeException {
    public LinkNotFoundException(String shortCode) {
        super("No link found for code '" + shortCode + "'");
    }
}
