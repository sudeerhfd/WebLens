package com.weblens.exception;

/**
 * Thrown when fetching or reading the target website fails due to network or HTTP errors.
 */
public class WebsiteFetchException extends RuntimeException {

    public WebsiteFetchException(String message) {
        super(message);
    }

    public WebsiteFetchException(String message, Throwable cause) {
        super(message, cause);
    }
}
