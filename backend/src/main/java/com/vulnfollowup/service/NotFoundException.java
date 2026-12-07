package com.vulnfollowup.service;

// La API la convierte en un 404
public class NotFoundException extends RuntimeException {

    public NotFoundException(String message) {
        super(message);
    }

}
