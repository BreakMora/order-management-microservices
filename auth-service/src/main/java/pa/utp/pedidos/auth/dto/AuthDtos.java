package pa.utp.pedidos.auth.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public final class AuthDtos {
    private AuthDtos() {}

    public record RegisterRequest(
            @NotBlank @Size(min = 3, max = 60) String username,
            @NotBlank @Size(min = 6, max = 72) String password,
            @NotBlank @Size(max = 120) String name,
            @NotBlank @Email @Size(max = 160) String email,
            @Size(max = 30) String phone) {}

    public record RegisterResponse(Long userId, String username) {}

    public record LoginRequest(@NotBlank String username, @NotBlank String password) {}

    public record LoginResponse(String accessToken, String tokenType, long expiresIn, String role) {}

    /** Cuerpo que se envía a User Service (POST /internal/users). */
    public record UserProfileRequest(String name, String email, String phone) {}

    /** Respuesta de User Service; solo interesa el id. */
    public record UserProfileResponse(Long id) {}
}
