package pa.utp.pedidos.order.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.test.util.ReflectionTestUtils;
import pa.utp.pedidos.common.ApiException;
import pa.utp.pedidos.common.CurrentUser;
import pa.utp.pedidos.order.client.NotificationClient;
import pa.utp.pedidos.order.client.ProductClient;
import pa.utp.pedidos.order.client.UserClient;
import pa.utp.pedidos.order.dto.OrderDtos.*;
import pa.utp.pedidos.order.model.Order;
import pa.utp.pedidos.order.model.OrderRepository;
import pa.utp.pedidos.order.model.OrderStatus;

@ExtendWith(MockitoExtension.class)
class OrderServiceTest {
    @Mock OrderRepository repo;
    @Mock ProductClient products;
    @Mock NotificationClient notifications;
    @Mock UserClient users;
    @InjectMocks OrderService service;

    static final CurrentUser ADMIN = new CurrentUser(1, "ADMIN");
    static final CurrentUser USER = new CurrentUser(5, "USER");

    private static void status(Runnable r, HttpStatus s) {
        assertThatThrownBy(r::run).isInstanceOfSatisfying(ApiException.class, e -> assertThat(e.getStatus()).isEqualTo(s));
    }

    private static Order order(long userId, OrderStatus st) {
        Order o = new Order();
        o.setUserId(userId);
        o.setStatus(st);
        ReflectionTestUtils.setField(o, "id", 1L);
        return o;
    }

    @Test
    void createCopiaPrecioCalculaTotalYNotifica() {
        when(users.find(5L)).thenReturn(Optional.of(new UserInfo(5L, true)));
        when(products.find(10L)).thenReturn(Optional.of(new ProductInfo(10L, "A", new BigDecimal("2.50"), true)));
        when(products.find(11L)).thenReturn(Optional.of(new ProductInfo(11L, "B", new BigDecimal("4.00"), true)));
        when(repo.save(any(Order.class))).thenAnswer(i -> {
            Order o = i.getArgument(0);
            ReflectionTestUtils.setField(o, "id", 1L);
            return o;
        });

        OrderResponse r = service.create(USER, new CreateOrderRequest(
                List.of(new ItemRequest(10L, 2), new ItemRequest(11L, 1))));

        assertThat(r.status()).isEqualTo(OrderStatus.CREATED);
        assertThat(r.userId()).isEqualTo(5L);
        assertThat(r.total()).isEqualByComparingTo("9.00");
        assertThat(r.items()).hasSize(2);
        assertThat(r.items().get(0).unitPrice()).isEqualByComparingTo("2.50");
        assertThat(r.items().get(0).subtotal()).isEqualByComparingTo("5.00");
        verify(notifications).notifyOrder(5L, 1L, "ORDER_CREATED", "CREATED");
    }

    @Test
    void createConProductoInexistenteDa400() {
        when(users.find(5L)).thenReturn(Optional.of(new UserInfo(5L, true)));
        when(products.find(99L)).thenReturn(Optional.empty());

        status(() -> service.create(USER, new CreateOrderRequest(List.of(new ItemRequest(99L, 1)))), HttpStatus.BAD_REQUEST);
        verify(repo, never()).save(any());
        verify(notifications, never()).notifyOrder(anyLong(), anyLong(), any(), any());
    }

    @Test
    void createConProductoInactivoDa400() {
        when(users.find(5L)).thenReturn(Optional.of(new UserInfo(5L, true)));
        when(products.find(10L)).thenReturn(Optional.of(new ProductInfo(10L, "A", BigDecimal.ONE, false)));

        status(() -> service.create(USER, new CreateOrderRequest(List.of(new ItemRequest(10L, 1)))), HttpStatus.BAD_REQUEST);
        verify(repo, never()).save(any());
    }

    @Test
    void createConUsuarioInactivoOInexistenteDa403() {
        when(users.find(5L)).thenReturn(Optional.of(new UserInfo(5L, false)), Optional.empty());
        var req = new CreateOrderRequest(List.of(new ItemRequest(10L, 1)));

        status(() -> service.create(USER, req), HttpStatus.FORBIDDEN);
        status(() -> service.create(USER, req), HttpStatus.FORBIDDEN);
        verify(products, never()).find(anyLong());
        verify(repo, never()).save(any());
    }

    @Test
    void createComoAdminDa403() {
        status(() -> service.create(ADMIN, new CreateOrderRequest(List.of(new ItemRequest(10L, 1)))), HttpStatus.FORBIDDEN);
    }

    @Test
    void listUserVeSoloLosSuyosYAdminTodos() {
        when(repo.findByUserIdOrderByIdDesc(5L)).thenReturn(List.of(order(5, OrderStatus.CREATED)));
        when(repo.findAllByOrderByIdDesc()).thenReturn(List.of(order(5, OrderStatus.CREATED), order(6, OrderStatus.SHIPPED)));

        assertThat(service.list(USER)).hasSize(1);
        assertThat(service.list(ADMIN)).hasSize(2);
    }

    @Test
    void getPermiteDuenoYAdminPeroNoAjeno() {
        when(repo.findById(1L)).thenReturn(Optional.of(order(5, OrderStatus.CREATED)));

        assertThat(service.get(USER, 1).userId()).isEqualTo(5L);
        assertThat(service.get(ADMIN, 1).userId()).isEqualTo(5L);
        status(() -> service.get(new CurrentUser(6, "USER"), 1), HttpStatus.FORBIDDEN);
    }

    @Test
    void getInexistenteDa404() {
        when(repo.findById(9L)).thenReturn(Optional.empty());

        status(() -> service.get(ADMIN, 9), HttpStatus.NOT_FOUND);
    }

    @Test
    void changeStatusValidoActualizaYNotifica() {
        Order o = order(5, OrderStatus.CREATED);
        when(repo.findById(1L)).thenReturn(Optional.of(o));
        when(repo.save(o)).thenReturn(o);

        OrderResponse r = service.changeStatus(ADMIN, 1, OrderStatus.CONFIRMED);

        assertThat(r.status()).isEqualTo(OrderStatus.CONFIRMED);
        verify(notifications).notifyOrder(5L, 1L, "ORDER_STATUS_CHANGED", "CONFIRMED");
    }

    @Test
    void changeStatusInvalidoDa409() {
        when(repo.findById(1L)).thenReturn(Optional.of(order(5, OrderStatus.CREATED)));

        status(() -> service.changeStatus(ADMIN, 1, OrderStatus.DELIVERED), HttpStatus.CONFLICT);
        verify(repo, never()).save(any());
    }

    @Test
    void changeStatusSoloAdmin() {
        status(() -> service.changeStatus(USER, 1, OrderStatus.CONFIRMED), HttpStatus.FORBIDDEN);
    }

    @Test
    void changeStatusDePedidoInexistenteDa404() {
        when(repo.findById(9L)).thenReturn(Optional.empty());

        status(() -> service.changeStatus(ADMIN, 9, OrderStatus.CONFIRMED), HttpStatus.NOT_FOUND);
    }

    @Test
    void transicionesPermitidas() {
        assertThat(OrderStatus.CREATED.canMoveTo(OrderStatus.CONFIRMED)).isTrue();
        assertThat(OrderStatus.CREATED.canMoveTo(OrderStatus.CANCELLED)).isTrue();
        assertThat(OrderStatus.CREATED.canMoveTo(OrderStatus.SHIPPED)).isFalse();
        assertThat(OrderStatus.CONFIRMED.canMoveTo(OrderStatus.SHIPPED)).isTrue();
        assertThat(OrderStatus.CONFIRMED.canMoveTo(OrderStatus.CANCELLED)).isTrue();
        assertThat(OrderStatus.SHIPPED.canMoveTo(OrderStatus.DELIVERED)).isTrue();
        assertThat(OrderStatus.SHIPPED.canMoveTo(OrderStatus.CANCELLED)).isFalse();
        assertThat(OrderStatus.DELIVERED.next()).isEmpty();
        assertThat(OrderStatus.CANCELLED.next()).isEmpty();
    }
}
