package pa.utp.pedidos.order.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import pa.utp.pedidos.order.model.Order;
import pa.utp.pedidos.order.model.OrderItem;
import pa.utp.pedidos.order.model.OrderStatus;

public final class OrderDtos {
    private OrderDtos() {}

    public record ItemRequest(@NotNull Long productId, @Min(1) int quantity) {}

    public record CreateOrderRequest(@NotEmpty List<@Valid @NotNull ItemRequest> items) {}

    public record StatusRequest(@NotNull OrderStatus status) {}

    public record ItemResponse(Long productId, int quantity, BigDecimal unitPrice, BigDecimal subtotal) {
        static ItemResponse of(OrderItem i) {
            return new ItemResponse(i.getProductId(), i.getQuantity(), i.getUnitPrice(),
                    i.getUnitPrice().multiply(BigDecimal.valueOf(i.getQuantity())));
        }
    }

    public record OrderResponse(Long id, Long userId, OrderStatus status, BigDecimal total, LocalDateTime createdAt,
                                LocalDateTime updatedAt, List<ItemResponse> items) {
        public static OrderResponse of(Order o) {
            return new OrderResponse(o.getId(), o.getUserId(), o.getStatus(), o.getTotal(), o.getCreatedAt(),
                    o.getUpdatedAt(), o.getItems().stream().map(ItemResponse::of).toList());
        }
    }

    /** Respuesta de User Service (GET /internal/users/{id}). */
    public record UserInfo(Long id, boolean active) {}

    /** Respuesta de Product Service (GET /internal/products/{id}). */
    public record ProductInfo(Long id, String name, BigDecimal price, boolean active) {}
}
