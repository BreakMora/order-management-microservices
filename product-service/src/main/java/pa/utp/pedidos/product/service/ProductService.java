package pa.utp.pedidos.product.service;

import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pa.utp.pedidos.common.ApiException;
import pa.utp.pedidos.common.CurrentUser;
import pa.utp.pedidos.product.dto.ProductDtos.ProductRequest;
import pa.utp.pedidos.product.dto.ProductDtos.ProductResponse;
import pa.utp.pedidos.product.model.Product;
import pa.utp.pedidos.product.model.ProductRepository;

@Service
public class ProductService {
    private final ProductRepository repo;

    public ProductService(ProductRepository repo) { this.repo = repo; }

    /** Solo activos; {@code all=true} (incluye inactivos) solo lo respeta para ADMIN, para USER se ignora (A-05). */
    @Transactional(readOnly = true)
    public List<ProductResponse> list(CurrentUser caller, boolean all) {
        boolean includeInactive = all && caller.isAdmin();
        List<Product> products = includeInactive ? repo.findAll() : repo.findByActiveTrueOrderById();
        return products.stream().map(ProductResponse::of).toList();
    }

    @Transactional(readOnly = true)
    public ProductResponse get(long id) { return ProductResponse.of(find(id)); }

    @Transactional
    public ProductResponse create(CurrentUser caller, ProductRequest req) {
        caller.requireAdmin();
        Product p = new Product();
        apply(p, req);
        return ProductResponse.of(repo.save(p));
    }

    @Transactional
    public ProductResponse update(CurrentUser caller, long id, ProductRequest req) {
        caller.requireAdmin();
        Product p = find(id);
        apply(p, req);
        return ProductResponse.of(repo.save(p));
    }

    @Transactional
    public void deactivate(CurrentUser caller, long id) {
        caller.requireAdmin();
        Product p = find(id);
        p.setActive(false);
        repo.save(p);
    }

    private Product find(long id) {
        return repo.findById(id).orElseThrow(() -> ApiException.notFound("Producto no encontrado"));
    }

    private static void apply(Product p, ProductRequest req) {
        p.setName(req.name().trim());
        p.setDescription(req.description());
        p.setPrice(req.price());
    }
}
