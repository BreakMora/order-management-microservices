package pa.utp.pedidos.user.web;

import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import pa.utp.pedidos.common.CurrentUser;
import pa.utp.pedidos.user.dto.UserDtos.UserRequest;
import pa.utp.pedidos.user.dto.UserDtos.UserResponse;
import pa.utp.pedidos.user.service.UserService;

@RestController
public class UserController {
    private final UserService service;

    public UserController(UserService service) { this.service = service; }

    @GetMapping("/api/users")
    public List<UserResponse> list(CurrentUser caller) { return service.list(caller); }

    @GetMapping("/api/users/{id}")
    public UserResponse get(CurrentUser caller, @PathVariable long id) { return service.get(caller, id); }

    @PutMapping("/api/users/{id}")
    public UserResponse update(CurrentUser caller, @PathVariable long id, @Valid @RequestBody UserRequest req) {
        return service.update(caller, id, req);
    }

    @PatchMapping("/api/users/{id}/deactivate")
    public ResponseEntity<Void> deactivate(CurrentUser caller, @PathVariable long id) {
        service.deactivate(caller, id);
        return ResponseEntity.noContent().build();
    }

    // --- internos (el Gateway no los enruta) ---

    @PostMapping("/internal/users")
    @ResponseStatus(HttpStatus.CREATED)
    public UserResponse create(@Valid @RequestBody UserRequest req) { return service.create(req); }

    @GetMapping("/internal/users/{id}")
    public UserResponse getInternal(@PathVariable long id) { return service.getInternal(id); }
}
