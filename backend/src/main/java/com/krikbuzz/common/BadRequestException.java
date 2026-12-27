package com.krikbuzz.common;

/** 400 - semantically invalid request. */
public class BadRequestException extends RuntimeException {
    public BadRequestException(String message) {
        super(message);
    }
}
