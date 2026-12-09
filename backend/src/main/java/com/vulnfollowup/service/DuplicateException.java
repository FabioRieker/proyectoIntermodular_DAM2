package com.vulnfollowup.service;

// Se lanza cuando el registro ya existe o no se puede borrar porque otro depende de él (HTTP 409).
public class DuplicateException extends RuntimeException {

    public DuplicateException(String message) {
        super(message);
    }
}
