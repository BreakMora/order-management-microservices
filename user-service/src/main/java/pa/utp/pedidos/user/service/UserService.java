package pa.utp.pedidos.user.service;

import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pa.utp.pedidos.common.ApiException;
import pa.utp.pedidos.common.CurrentUser;
import pa.utp.pedidos.user.client.AuthClient;
import pa.utp.pedidos.user.dto.UserDtos.UserRequest;
import pa.utp.pedidos.user.dto.UserDtos.UserResponse;
import pa.utp.pedidos.user.model.User;
import pa.utp.pedidos.user.model.UserRepository;

@Service
public class UserService {
    private final UserRepository repo;
    private final AuthClient authClient;

    public UserService(UserRepository repo, AuthClient authClient) {
        this.repo = repo;
        this.authClient = authClient;
    }

    /** Uso interno (Auth → User): crea el perfil. */
    @Transactional
    public UserResponse create(UserRequest req) {
        String email = normalize(req.email());
        if (repo.existsByEmail(email)) throw ApiException.conflict("El correo ya está registrado");
        User u = new User();
        apply(u, req, email);
        return UserResponse.of(repo.save(u));
    }

    /** Uso interno (Notification → User): datos del destinatario. */
    @Transactional(readOnly = true)
    public UserResponse getInternal(long id) {
        return UserResponse.of(find(id));
    }

    @Transactional(readOnly = true)
    public List<UserResponse> list(CurrentUser caller) {
        caller.requireAdmin();
        return repo.findAll().stream().map(UserResponse::of).toList();
    }

    @Transactional(readOnly = true)
    public UserResponse get(CurrentUser caller, long id) {
        caller.requireAdminOr(id);
        return UserResponse.of(find(id));
    }

    @Transactional
    public UserResponse update(CurrentUser caller, long id, UserRequest req) {
        caller.requireAdminOr(id);
        User u = find(id);
        String email = normalize(req.email());
        if (repo.existsByEmailAndIdNot(email, id)) throw ApiException.conflict("El correo ya está registrado");
        apply(u, req, email);
        return UserResponse.of(repo.save(u));
    }

    @Transactional
    public void deactivate(CurrentUser caller, long id) {
        caller.requireAdmin();
        if (caller.id() == id) throw ApiException.conflict("Un administrador no puede desactivarse a sí mismo");
        User u = find(id);
        u.setActive(false);
        repo.save(u);
        authClient.deactivateCredentials(id); // si falla, la transacción se revierte
    }

    private User find(long id) {
        return repo.findById(id).orElseThrow(() -> ApiException.notFound("Usuario no encontrado"));
    }

    private static void apply(User u, UserRequest req, String email) {
        u.setName(req.name().trim());
        u.setEmail(email);
        u.setPhone(req.phone());
    }

    private static String normalize(String email) {
        return email.trim().toLowerCase();
    }
}
