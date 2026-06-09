package com.atomictracker.repository;

/** Unchecked wrapper for I/O failures in the storage layer. */
public class StorageException extends RuntimeException {
    public StorageException(String message, Throwable cause) {
        super(message, cause);
    }
}
