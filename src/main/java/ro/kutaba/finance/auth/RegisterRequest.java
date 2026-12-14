package ro.kutaba.finance.auth;

import jakarta.validation.constraints.Size;
import jakarta.validation.constraints.NotBlank;

public record RegisterRequest(
    @NotBlank(message = "Username is required")
    @Size(min = 3, max = 30, message = "Username must be between 3 and 30 characters")
    String username,

    @NotBlank(message = "Password is required")
    // BCrypt only uses the first 72 bytes of a password, so longer ones are rejected instead of silently cut
    @Size(min = 8, max = 72, message = "Password must be between 8 and 72 characters")
    String password
) {
} 
    
