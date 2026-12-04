package pa.utp.pedidos.notification.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.mail.MailSendException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import pa.utp.pedidos.common.ApiException;
import pa.utp.pedidos.common.CurrentUser;
import pa.utp.pedidos.notification.client.UserClient;
import pa.utp.pedidos.notification.dto.NotificationDtos.NotificationRequest;
import pa.utp.pedidos.notification.dto.NotificationDtos.NotificationResponse;
import pa.utp.pedidos.notification.dto.NotificationDtos.UserInfo;
import pa.utp.pedidos.notification.model.Notification;
import pa.utp.pedidos.notification.model.NotificationRepository;

@ExtendWith(MockitoExtension.class)
class NotificationServiceTest {
    @Mock NotificationRepository repo;
    @Mock UserClient users;
    @Mock JavaMailSender mail;
    NotificationService service;

    static final CurrentUser ADMIN = new CurrentUser(1, "ADMIN");
    static final CurrentUser USER = new CurrentUser(2, "USER");

    @BeforeEach
    void setUp() {
        service = new NotificationService(repo, users, mail, "pedidos@test");
        org.mockito.Mockito.lenient().when(repo.save(any(Notification.class))).thenAnswer(i -> i.getArgument(0));
    }

    @Test
    void enviaCorreoYRegistraSent() {
        when(users.find(5L)).thenReturn(new UserInfo(5L, "Ana", "ana@x.com"));

        NotificationResponse r = service.send(new NotificationRequest(5L, 7L, "ORDER_CREATED", "CREATED"));

        ArgumentCaptor<SimpleMailMessage> m = ArgumentCaptor.forClass(SimpleMailMessage.class);
        verify(mail).send(m.capture());
        assertThat(m.getValue().getTo()).containsExactly("ana@x.com");
        assertThat(m.getValue().getFrom()).isEqualTo("pedidos@test");
        assertThat(m.getValue().getSubject()).contains("#7");
        assertThat(m.getValue().getText()).contains("Ana").contains("recibido");
        assertThat(r.status()).isEqualTo("SENT");
        assertThat(r.recipient()).isEqualTo("ana@x.com");
        assertThat(r.error()).isNull();
    }

    @Test
    void cambioDeEstadoUsaElEstadoEnElAsunto() {
        when(users.find(5L)).thenReturn(new UserInfo(5L, "Ana", "ana@x.com"));

        NotificationResponse r = service.send(new NotificationRequest(5L, 7L, "ORDER_STATUS_CHANGED", "SHIPPED"));

        assertThat(r.subject()).isEqualTo("Pedido #7: SHIPPED");
        assertThat(r.orderStatus()).isEqualTo("SHIPPED");
    }

    @Test
    void siFallaElSmtpRegistraFailedSinLanzar() {
        when(users.find(5L)).thenReturn(new UserInfo(5L, "Ana", "ana@x.com"));
        doThrow(new MailSendException("sin conexión")).when(mail).send(any(SimpleMailMessage.class));

        NotificationResponse r = service.send(new NotificationRequest(5L, 7L, "ORDER_CREATED", "CREATED"));

        assertThat(r.status()).isEqualTo("FAILED");
        assertThat(r.error()).contains("sin conexión");
    }

    @Test
    void siFallaLaConsultaDelUsuarioRegistraFailed() {
        when(users.find(5L)).thenThrow(new IllegalStateException());

        NotificationResponse r = service.send(new NotificationRequest(5L, 7L, "ORDER_CREATED", "CREATED"));

        assertThat(r.status()).isEqualTo("FAILED");
        assertThat(r.error()).isEqualTo("Error desconocido");
        verify(mail, never()).send(any(SimpleMailMessage.class));
    }

    @Test
    void mensajeDeErrorLargoSeTrunca() {
        when(users.find(5L)).thenThrow(new IllegalStateException("x".repeat(600)));

        assertThat(service.send(new NotificationRequest(5L, 7L, "E", "S")).error()).hasSize(480);
    }

    @Test
    void listSoloAdminConFiltroOpcional() {
        when(repo.findAllByOrderByIdDesc()).thenReturn(List.of(new Notification(), new Notification()));
        when(repo.findByOrderIdOrderByIdDesc(7L)).thenReturn(List.of(new Notification()));

        assertThat(service.list(ADMIN, null)).hasSize(2);
        assertThat(service.list(ADMIN, 7L)).hasSize(1);
        assertThatThrownBy(() -> service.list(USER, null))
                .isInstanceOfSatisfying(ApiException.class, e -> assertThat(e.getStatus()).isEqualTo(HttpStatus.FORBIDDEN));
    }

    @Test
    void getDevuelveOLanza404() {
        when(repo.findById(1L)).thenReturn(Optional.of(new Notification()));
        when(repo.findById(9L)).thenReturn(Optional.empty());

        assertThat(service.get(ADMIN, 1)).isNotNull();
        assertThatThrownBy(() -> service.get(ADMIN, 9))
                .isInstanceOfSatisfying(ApiException.class, e -> assertThat(e.getStatus()).isEqualTo(HttpStatus.NOT_FOUND));
        assertThatThrownBy(() -> service.get(USER, 1))
                .isInstanceOfSatisfying(ApiException.class, e -> assertThat(e.getStatus()).isEqualTo(HttpStatus.FORBIDDEN));
    }
}
