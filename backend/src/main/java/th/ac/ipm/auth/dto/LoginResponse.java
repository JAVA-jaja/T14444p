package th.ac.ipm.auth.dto;

public record LoginResponse(String token, String tokenType, String message, String role, String name) { }
