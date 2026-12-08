package com.satyam.auditapi.dto;

public record AuthResponse(
    String accessToken,
    String tokenType,
    String email,
    String role
) {}
