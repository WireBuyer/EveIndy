package com.wirebuyer.eveindy_backend;

// ESI data isn't in memory yet, e.g. right after a first deploy. ApiExceptionHandler turns it into a 503.
public class DataNotLoadedException extends RuntimeException {

    public DataNotLoadedException(String message) {
        super(message);
    }
}
