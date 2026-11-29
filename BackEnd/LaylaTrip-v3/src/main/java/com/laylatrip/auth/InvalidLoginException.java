package com.laylatrip.auth;
public class InvalidLoginException extends RuntimeException {
    public InvalidLoginException(){super("Invalid email or password");}
}
