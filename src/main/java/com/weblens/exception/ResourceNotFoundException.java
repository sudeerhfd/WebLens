package com.weblens.exception;

/**
 * Thrown when a requested analysis or resource cannot be found.
 */
public class ResourceNotFoundException extends RuntimeException {

    public ResourceNotFoundException(String message) {
        super(message);
    }
}
