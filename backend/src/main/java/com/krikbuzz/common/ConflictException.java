package com.krikbuzz.common;

/** 409 - request conflicts with existing state (duplicate prediction, locked over, ...). */
public class ConflictException extends RuntimeException {
    public ConflictException(String message) {
        super(message);
    }
}
