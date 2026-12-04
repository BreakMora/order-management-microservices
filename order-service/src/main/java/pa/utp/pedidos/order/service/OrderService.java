package pa.utp.pedidos.order.service;

import java.math.BigDecimal;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pa.utp.pedidos.common.ApiException;
import pa.utp.pedidos.common.CurrentUser;
import pa.utp.pedidos.order.client.NotificationClient;
import pa.utp.pedidos.order.client.ProductClient;
import pa.utp.pedidos.order.client.UserClient;
import pa.utp.pedidos.order.dto.OrderDtos.*;
import pa.utp.pedidos.order.model.Order;
import pa.utp.pedidos.order.model.OrderItem;
import pa.utp.pedidos.order.model.OrderRepository;
import pa.utp.pedidos.order.model.OrderStatus;

@Service
public class OrderService {
    static final String EVENT_CREATED = "ORDER_CREATED";
    static final String EVENT_STATUS = "ORDER_STATUS_CHANGED";

    private final OrderRepository repo;
    private final ProductClient products;
    private final NotificationClient notifications;
    private final UserClient users;

    public OrderService(OrderRepository repo, ProductClient products, NotificationClient notifications,
                        UserClient users) {
        this.users = users;
        this.repo = repo;
        this.products = products;
        this.notifications = notifications;
    }

    /** Solo USER activo. Valida cada producto contra Product y copia su precio en unit_price. */
    @Transactional
    public OrderResponse create(CurrentUser caller, CreateOrderRequest req) {
        if (caller.isAdmin()) throw ApiException.forbidden("Solo un usuario con rol USER crea pedidos");
        if (!users.find(caller.id()).map(UserInfo::active).orElse(false)) {
            throw ApiException.forbidden("El usuario está inactivo");
        }
        Order order = new Order();
        order.setUserId(caller.id());
        BigDecimal total = BigDecimal.ZERO;
        for (ItemRequest item : req.items()) {
            ProductInfo p = products.find(item.productId())
                    .orElseThrow(() -> ApiException.badRequest("El producto " + item.productId() + " no existe"));
            if (!p.active()) throw ApiException.badRequest("El producto " + p.id() + " no está activo");
            order.getItems().add(new OrderItem(p.id(), item.quantity(), p.price()));
            total = total.add(p.price().multiply(BigDecimal.valueOf(item.quantity())));
        }
        order.setTotal(total);
        Order saved = repo.save(order);
        notifications.notifyOrder(saved.getUserId(), saved.getId(), EVENT_CREATED, saved.getStatus().name());
        return OrderResponse.of(saved);
    }

    @Transactional(readOnly = true)
    public List<OrderResponse> list(CurrentUser caller) {
        List<Order> orders = caller.isAdmin() ? repo.findAllByOrderByIdDesc()
                : repo.findByUserIdOrderByIdDesc(caller.id());
        return orders.stream().map(OrderResponse::of).toList();
    }

    @Transactional(readOnly = true)
    public OrderResponse get(CurrentUser caller, long id) {
        Order o = find(id);
        caller.requireAdminOr(o.getUserId());
        return OrderResponse.of(o);
    }

    /** Solo ADMIN. Transición inválida: 409. */
    @Transactional
    public OrderResponse changeStatus(CurrentUser caller, long id, OrderStatus target) {
        caller.requireAdmin();
        Order o = find(id);
        if (!o.getStatus().canMoveTo(target)) {
            throw ApiException.conflict("Transición inválida: " + o.getStatus() + " a " + target);
        }
        o.setStatus(target);
        Order saved = repo.save(o);
        notifications.notifyOrder(saved.getUserId(), saved.getId(), EVENT_STATUS, target.name());
        return OrderResponse.of(saved);
    }

    private Order find(long id) {
        return repo.findById(id).orElseThrow(() -> ApiException.notFound("Pedido no encontrado"));
    }
}
