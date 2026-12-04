package pa.utp.pedidos.product.web;

import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import pa.utp.pedidos.common.CurrentUser;
import pa.utp.pedidos.product.dto.ProductDtos.ProductRequest;
import pa.utp.pedidos.product.dto.ProductDtos.ProductResponse;
import pa.utp.pedidos.product.service.ProductService;

@RestController
public class ProductController {
    private final ProductService service;

    public ProductController(ProductService service) { this.service = service; }

    @GetMapping("/api/products")
    public List<ProductResponse> list(CurrentUser caller, @RequestParam(defaultValue = "false") boolean all) {
        return service.list(caller, all);
    }

    @GetMapping("/api/products/{id}")
    public ProductResponse get(CurrentUser caller, @PathVariable long id) { return service.get(id); }

    @PostMapping("/api/products")
    @ResponseStatus(HttpStatus.CREATED)
    public ProductResponse create(CurrentUser caller, @Valid @RequestBody ProductRequest req) {
        return service.create(caller, req);
    }

    @PutMapping("/api/products/{id}")
    public ProductResponse update(CurrentUser caller, @PathVariable long id, @Valid @RequestBody ProductRequest req) {
        return service.update(caller, id, req);
    }

    @PatchMapping("/api/products/{id}/deactivate")
    public ResponseEntity<Void> deactivate(CurrentUser caller, @PathVariable long id) {
        service.deactivate(caller, id);
        return ResponseEntity.noContent().build();
    }

    // interno (Order → Product); el Gateway no lo enruta
    @GetMapping("/internal/products/{id}")
    public ProductResponse getInternal(@PathVariable long id) { return service.get(id); }
}
