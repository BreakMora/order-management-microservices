package pa.utp.pedidos.order.model;

import java.util.EnumSet;
import java.util.Set;

/** CREATED, CONFIRMED, SHIPPED, DELIVERED en ese orden; CANCELLED desde CREATED o CONFIRMED. */
public enum OrderStatus {
    CREATED, CONFIRMED, SHIPPED, DELIVERED, CANCELLED;

    public Set<OrderStatus> next() {
        return switch (this) {
            case CREATED -> EnumSet.of(CONFIRMED, CANCELLED);
            case CONFIRMED -> EnumSet.of(SHIPPED, CANCELLED);
            case SHIPPED -> EnumSet.of(DELIVERED);
            case DELIVERED, CANCELLED -> EnumSet.noneOf(OrderStatus.class);
        };
    }

    public boolean canMoveTo(OrderStatus target) { return next().contains(target); }
}
