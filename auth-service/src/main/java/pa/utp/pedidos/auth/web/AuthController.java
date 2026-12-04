package pa.utp.pedidos.auth.web;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import pa.utp.pedidos.auth.dto.AuthDtos.*;
import pa.utp.pedidos.auth.service.AuthService;

@RestController
public class AuthController {
    private final AuthService service;

    public AuthController(AuthService service) { this.service = service; }

    @PostMapping("/api/auth/register")
    @ResponseStatus(HttpStatus.CREATED)
    public RegisterResponse register(@Valid @RequestBody RegisterRequest req) { return service.register(req); }

    @PostMapping("/api/auth/login")
    public LoginResponse login(@Valid @RequestBody LoginRequest req) { return service.login(req); }

    // interno (User → Auth); el Gateway no lo enruta
    @PatchMapping("/internal/credentials/{userId}/deactivate")
    public ResponseEntity<Void> deactivate(@PathVariable long userId) {
        service.deactivate(userId);
        return ResponseEntity.noContent().build();
    }
}
