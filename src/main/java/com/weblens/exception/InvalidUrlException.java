package com.weblens.exception;

/**
 * Thrown when a user-supplied URL is malformed, unsupported, or targets a restricted network address.
 */
public class InvalidUrlException extends RuntimeException {

    public InvalidUrlException(String message) {
        super(message);
    }
}
