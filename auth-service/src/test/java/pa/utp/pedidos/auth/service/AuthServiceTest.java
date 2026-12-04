package pa.utp.pedidos.auth.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import java.nio.charset.StandardCharsets;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import pa.utp.pedidos.auth.client.UserClient;
import pa.utp.pedidos.auth.dto.AuthDtos.*;
import pa.utp.pedidos.auth.model.Credential;
import pa.utp.pedidos.auth.model.CredentialRepository;
import pa.utp.pedidos.common.ApiException;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {
    @Mock CredentialRepository repo;
    @Mock UserClient userClient;
    @Mock PasswordEncoder encoder;
    @Mock JwtService jwt;
    @InjectMocks AuthService service;

    private static RegisterRequest reg() {
        return new RegisterRequest(" ana ", "secret123", "Ana", "ana@x.com", "600");
    }

    @Test
    void registerCreaPerfilYCredencialesConRolUser() {
        when(repo.existsByUsername("ana")).thenReturn(false);
        when(userClient.createProfile(any())).thenReturn(7L);
        when(encoder.encode("secret123")).thenReturn("HASH");

        RegisterResponse r = service.register(reg());

        assertThat(r).isEqualTo(new RegisterResponse(7L, "ana"));
        ArgumentCaptor<Credential> c = ArgumentCaptor.forClass(Credential.class);
        verify(repo).save(c.capture());
        assertThat(c.getValue().getRole()).isEqualTo("USER");
        assertThat(c.getValue().getUserId()).isEqualTo(7L);
        assertThat(c.getValue().getPasswordHash()).isEqualTo("HASH");
    }

    @Test
    void registerConUsernameDuplicadoDa409YNoCreaPerfil() {
        when(repo.existsByUsername("ana")).thenReturn(true);

        assertThatThrownBy(() -> service.register(reg()))
                .isInstanceOfSatisfying(ApiException.class, e -> assertThat(e.getStatus()).isEqualTo(HttpStatus.CONFLICT));
        verify(userClient, never()).createProfile(any());
        verify(repo, never()).save(any());
    }

    @Test
    void ensureAdminNoHaceNadaSiYaExiste() {
        when(repo.existsByUsername("admin")).thenReturn(true);

        assertThat(service.ensureAdmin("admin", "pw", "Admin", "a@x.com")).isFalse();
        verify(userClient, never()).createProfile(any());
    }

    @Test
    void ensureAdminCreaCredencialesConRolAdmin() {
        when(repo.existsByUsername("admin")).thenReturn(false);
        when(userClient.createProfile(any())).thenReturn(1L);
        when(encoder.encode("pw")).thenReturn("H");

        assertThat(service.ensureAdmin("admin", "pw", "Admin", "a@x.com")).isTrue();
        ArgumentCaptor<Credential> c = ArgumentCaptor.forClass(Credential.class);
        verify(repo).save(c.capture());
        assertThat(c.getValue().getRole()).isEqualTo("ADMIN");
    }

    @Test
    void loginCorrectoEmiteToken() {
        Credential c = new Credential(7L, "ana", "HASH", "USER");
        when(repo.findByUsername("ana")).thenReturn(Optional.of(c));
        when(encoder.matches("secret123", "HASH")).thenReturn(true);
        when(jwt.issue(7L, "USER")).thenReturn("TOKEN");
        when(jwt.getExpirationSeconds()).thenReturn(3600L);

        LoginResponse r = service.login(new LoginRequest("ana", "secret123"));

        assertThat(r).isEqualTo(new LoginResponse("TOKEN", "Bearer", 3600L, "USER"));
    }

    @Test
    void loginConClaveIncorrectaDa401() {
        when(repo.findByUsername("ana")).thenReturn(Optional.of(new Credential(7L, "ana", "HASH", "USER")));
        when(encoder.matches("mala", "HASH")).thenReturn(false);

        assertThatThrownBy(() -> service.login(new LoginRequest("ana", "mala")))
                .isInstanceOfSatisfying(ApiException.class, e -> assertThat(e.getStatus()).isEqualTo(HttpStatus.UNAUTHORIZED));
    }

    @Test
    void loginConUsuarioInexistenteDa401() {
        when(repo.findByUsername("x")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.login(new LoginRequest("x", "y")))
                .isInstanceOfSatisfying(ApiException.class, e -> assertThat(e.getStatus()).isEqualTo(HttpStatus.UNAUTHORIZED));
    }

    @Test
    void loginConCredencialesDesactivadasDa401() {
        Credential c = new Credential(7L, "ana", "HASH", "USER");
        c.setActive(false);
        when(repo.findByUsername("ana")).thenReturn(Optional.of(c));

        assertThatThrownBy(() -> service.login(new LoginRequest("ana", "secret123")))
                .isInstanceOfSatisfying(ApiException.class, e -> assertThat(e.getStatus()).isEqualTo(HttpStatus.UNAUTHORIZED));
        verify(encoder, never()).matches(any(), any());
    }

    @Test
    void deactivateMarcaInactivas() {
        Credential c = new Credential(7L, "ana", "HASH", "USER");
        when(repo.findByUserId(7L)).thenReturn(Optional.of(c));

        service.deactivate(7L);

        assertThat(c.isActive()).isFalse();
        verify(repo).save(c);
    }

    @Test
    void deactivateInexistenteDa404() {
        when(repo.findByUserId(9L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.deactivate(9L))
                .isInstanceOfSatisfying(ApiException.class, e -> assertThat(e.getStatus()).isEqualTo(HttpStatus.NOT_FOUND));
    }

    @Test
    void jwtLlevaSubjectYRolYExpira() {
        String secret = "una-clave-de-prueba-de-al-menos-32-caracteres!!";
        JwtService real = new JwtService(secret, 3600);

        var claims = Jwts.parser().verifyWith(Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8))).build()
                .parseSignedClaims(real.issue(42L, "ADMIN")).getPayload();

        assertThat(claims.getSubject()).isEqualTo("42");
        assertThat(claims.get("role", String.class)).isEqualTo("ADMIN");
        assertThat(claims.getExpiration().getTime() - claims.getIssuedAt().getTime()).isBetween(3_599_000L, 3_601_000L);
        assertThat(real.getExpirationSeconds()).isEqualTo(3600);
    }
}
