package pa.utp.pedidos.user.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.time.LocalDateTime;
import pa.utp.pedidos.user.model.User;

public final class UserDtos {
    private UserDtos() {}

    public record UserRequest(
            @NotBlank @Size(max = 120) String name,
            @NotBlank @Email @Size(max = 160) String email,
            @Size(max = 30) String phone) {}

    public record UserResponse(Long id, String name, String email, String phone, boolean active,
                               LocalDateTime createdAt) {
        public static UserResponse of(User u) {
            return new UserResponse(u.getId(), u.getName(), u.getEmail(), u.getPhone(), u.isActive(), u.getCreatedAt());
        }
    }
}
