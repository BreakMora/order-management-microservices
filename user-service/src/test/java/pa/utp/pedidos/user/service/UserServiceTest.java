package pa.utp.pedidos.user.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import pa.utp.pedidos.common.ApiException;
import pa.utp.pedidos.common.CurrentUser;
import pa.utp.pedidos.user.client.AuthClient;
import pa.utp.pedidos.user.dto.UserDtos.UserRequest;
import pa.utp.pedidos.user.dto.UserDtos.UserResponse;
import pa.utp.pedidos.user.model.User;
import pa.utp.pedidos.user.model.UserRepository;

@ExtendWith(MockitoExtension.class)
class UserServiceTest {
    @Mock UserRepository repo;
    @Mock AuthClient authClient;
    @InjectMocks UserService service;

    static final CurrentUser ADMIN = new CurrentUser(1, "ADMIN");
    static final CurrentUser USER5 = new CurrentUser(5, "USER");

    private static User user(long id) {
        User u = new User();
        u.setId(id);
        u.setName("Ana");
        u.setEmail("ana@x.com");
        return u;
    }

    private static void status(Runnable r, HttpStatus s) {
        assertThatThrownBy(r::run).isInstanceOfSatisfying(ApiException.class, e -> assertThat(e.getStatus()).isEqualTo(s));
    }

    @Test
    void createNormalizaElCorreo() {
        when(repo.existsByEmail("ana@x.com")).thenReturn(false);
        when(repo.save(any(User.class))).thenAnswer(i -> i.getArgument(0));

        UserResponse r = service.create(new UserRequest(" Ana ", " ANA@x.com ", "600"));

        assertThat(r.email()).isEqualTo("ana@x.com");
        assertThat(r.name()).isEqualTo("Ana");
        assertThat(r.active()).isTrue();
    }

    @Test
    void createConCorreoDuplicadoDa409() {
        when(repo.existsByEmail("ana@x.com")).thenReturn(true);

        status(() -> service.create(new UserRequest("Ana", "ana@x.com", null)), HttpStatus.CONFLICT);
        verify(repo, never()).save(any());
    }

    @Test
    void listSoloAdmin() {
        when(repo.findAll()).thenReturn(List.of(user(1), user(2)));

        assertThat(service.list(ADMIN)).hasSize(2);
        status(() -> service.list(USER5), HttpStatus.FORBIDDEN);
    }

    @Test
    void getPermiteAdminOElPropioUsuario() {
        when(repo.findById(5L)).thenReturn(Optional.of(user(5)));

        assertThat(service.get(ADMIN, 5).id()).isEqualTo(5L);
        assertThat(service.get(USER5, 5).id()).isEqualTo(5L);
        assertThat(service.getInternal(5).id()).isEqualTo(5L);
    }

    @Test
    void getDeOtroUsuarioDa403() {
        status(() -> service.get(USER5, 6), HttpStatus.FORBIDDEN);
    }

    @Test
    void getInexistenteDa404() {
        when(repo.findById(9L)).thenReturn(Optional.empty());

        status(() -> service.get(ADMIN, 9), HttpStatus.NOT_FOUND);
    }

    @Test
    void updateActualizaDatos() {
        User u = user(5);
        when(repo.findById(5L)).thenReturn(Optional.of(u));
        when(repo.existsByEmailAndIdNot("nuevo@x.com", 5L)).thenReturn(false);
        when(repo.save(u)).thenReturn(u);

        UserResponse r = service.update(USER5, 5, new UserRequest("Nuevo", "Nuevo@x.com", "999"));

        assertThat(r.name()).isEqualTo("Nuevo");
        assertThat(r.email()).isEqualTo("nuevo@x.com");
        assertThat(r.phone()).isEqualTo("999");
    }

    @Test
    void updateConCorreoDeOtroDa409() {
        when(repo.findById(5L)).thenReturn(Optional.of(user(5)));
        when(repo.existsByEmailAndIdNot("otro@x.com", 5L)).thenReturn(true);

        status(() -> service.update(USER5, 5, new UserRequest("A", "otro@x.com", null)), HttpStatus.CONFLICT);
    }

    @Test
    void updateDeOtroUsuarioDa403() {
        status(() -> service.update(USER5, 6, new UserRequest("A", "a@x.com", null)), HttpStatus.FORBIDDEN);
    }

    @Test
    void deactivateDesactivaPerfilYCredenciales() {
        User u = user(5);
        when(repo.findById(5L)).thenReturn(Optional.of(u));

        service.deactivate(ADMIN, 5);

        assertThat(u.isActive()).isFalse();
        verify(repo).save(u);
        verify(authClient).deactivateCredentials(5L);
    }

    @Test
    void adminNoPuedeDesactivarseASiMismoDa409() {
        status(() -> service.deactivate(ADMIN, 1), HttpStatus.CONFLICT);
        verify(repo, never()).save(any());
        verify(authClient, never()).deactivateCredentials(1L);
    }

    @Test
    void deactivateSoloAdmin() {
        status(() -> service.deactivate(USER5, 5), HttpStatus.FORBIDDEN);
        verify(authClient, never()).deactivateCredentials(5L);
    }
}
