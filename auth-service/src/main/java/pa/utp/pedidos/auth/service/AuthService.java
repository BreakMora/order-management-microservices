package pa.utp.pedidos.auth.service;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pa.utp.pedidos.auth.client.UserClient;
import pa.utp.pedidos.auth.dto.AuthDtos.*;
import pa.utp.pedidos.auth.model.Credential;
import pa.utp.pedidos.auth.model.CredentialRepository;
import pa.utp.pedidos.common.ApiException;

@Service
public class AuthService {
    private final CredentialRepository repo;
    private final UserClient userClient;
    private final PasswordEncoder encoder;
    private final JwtService jwt;

    public AuthService(CredentialRepository repo, UserClient userClient, PasswordEncoder encoder, JwtService jwt) {
        this.repo = repo;
        this.userClient = userClient;
        this.encoder = encoder;
        this.jwt = jwt;
    }

    /** Crea el perfil en User y las credenciales con rol USER. */
    public RegisterResponse register(RegisterRequest req) {
        return create(req.username().trim(), req.password(),
                new UserProfileRequest(req.name(), req.email(), req.phone()), "USER");
    }

    /** Admin inicial (lo invoca el arranque): crea perfil + credenciales con rol ADMIN si no existe. */
    public boolean ensureAdmin(String username, String password, String name, String email) {
        if (repo.existsByUsername(username)) return false;
        create(username, password, new UserProfileRequest(name, email, null), "ADMIN");
        return true;
    }

    private RegisterResponse create(String username, String password, UserProfileRequest profile, String role) {
        if (repo.existsByUsername(username)) throw ApiException.conflict("El nombre de usuario ya existe");
        long userId = userClient.createProfile(profile);
        repo.save(new Credential(userId, username, encoder.encode(password), role));
        return new RegisterResponse(userId, username);
    }

    @Transactional(readOnly = true)
    public LoginResponse login(LoginRequest req) {
        Credential c = repo.findByUsername(req.username().trim())
                .filter(Credential::isActive)
                .filter(x -> encoder.matches(req.password(), x.getPasswordHash()))
                .orElseThrow(() -> ApiException.unauthorized("Credenciales inválidas"));
        return new LoginResponse(jwt.issue(c.getUserId(), c.getRole()), "Bearer", jwt.getExpirationSeconds(),
                c.getRole());
    }

    @Transactional
    public void deactivate(long userId) {
        Credential c = repo.findByUserId(userId)
                .orElseThrow(() -> ApiException.notFound("Credenciales no encontradas"));
        c.setActive(false);
        repo.save(c);
    }
}
