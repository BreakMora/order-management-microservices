package pa.utp.pedidos.order.web;

import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import pa.utp.pedidos.common.CurrentUser;
import pa.utp.pedidos.order.dto.OrderDtos.*;
import pa.utp.pedidos.order.service.OrderService;

@RestController
@RequestMapping("/api/orders")
public class OrderController {
    private final OrderService service;

    public OrderController(OrderService service) { this.service = service; }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public OrderResponse create(CurrentUser caller, @Valid @RequestBody CreateOrderRequest req) {
        return service.create(caller, req);
    }

    @GetMapping
    public List<OrderResponse> list(CurrentUser caller) { return service.list(caller); }

    @GetMapping("/{id}")
    public OrderResponse get(CurrentUser caller, @PathVariable long id) { return service.get(caller, id); }

    @PatchMapping("/{id}/status")
    public OrderResponse status(CurrentUser caller, @PathVariable long id, @Valid @RequestBody StatusRequest req) {
        return service.changeStatus(caller, id, req.status());
    }
}
