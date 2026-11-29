package com.laylatrip.auth;
public record TokenResponse(String accessToken, String tokenType, long expiresInSeconds) { }
