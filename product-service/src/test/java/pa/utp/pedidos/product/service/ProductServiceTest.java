package pa.utp.pedidos.product.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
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
import pa.utp.pedidos.common.ApiException;
import pa.utp.pedidos.common.CurrentUser;
import pa.utp.pedidos.product.dto.ProductDtos.ProductRequest;
import pa.utp.pedidos.product.model.Product;
import pa.utp.pedidos.product.model.ProductRepository;

@ExtendWith(MockitoExtension.class)
class ProductServiceTest {
    @Mock ProductRepository repo;
    @InjectMocks ProductService service;

    static final CurrentUser ADMIN = new CurrentUser(1, "ADMIN");
    static final CurrentUser USER = new CurrentUser(2, "USER");
    static final ProductRequest REQ = new ProductRequest(" Lápiz ", "HB", new BigDecimal("1.50"));

    private static Product product(long id, boolean active) {
        Product p = new Product();
        p.setId(id);
        p.setName("P" + id);
        p.setPrice(BigDecimal.TEN);
        p.setActive(active);
        return p;
    }

    private static void status(Runnable r, HttpStatus s) {
        assertThatThrownBy(r::run).isInstanceOfSatisfying(ApiException.class, e -> assertThat(e.getStatus()).isEqualTo(s));
    }

    @Test
    void listSoloActivosPorDefecto() {
        when(repo.findByActiveTrueOrderById()).thenReturn(List.of(product(1, true)));

        assertThat(service.list(USER, false)).hasSize(1);
        verify(repo, never()).findAll();
    }

    @Test
    void listAllIncluyeInactivosSoloParaAdmin() {
        when(repo.findAll()).thenReturn(List.of(product(1, true), product(2, false)));

        assertThat(service.list(ADMIN, true)).hasSize(2);
    }

    @Test
    void listAllDeUserSeIgnoraYDevuelveSoloActivos() {
        when(repo.findByActiveTrueOrderById()).thenReturn(List.of(product(1, true)));

        assertThat(service.list(USER, true)).hasSize(1);
        verify(repo, never()).findAll();
    }

    @Test
    void getDevuelveElProducto() {
        when(repo.findById(1L)).thenReturn(Optional.of(product(1, true)));

        assertThat(service.get(1).id()).isEqualTo(1L);
    }

    @Test
    void getInexistenteDa404() {
        when(repo.findById(9L)).thenReturn(Optional.empty());

        status(() -> service.get(9), HttpStatus.NOT_FOUND);
    }

    @Test
    void createGuardaComoActivo() {
        when(repo.save(any(Product.class))).thenAnswer(i -> i.getArgument(0));

        var r = service.create(ADMIN, REQ);

        assertThat(r.name()).isEqualTo("Lápiz");
        assertThat(r.price()).isEqualByComparingTo("1.50");
        assertThat(r.active()).isTrue();
    }

    @Test
    void createSoloAdmin() {
        status(() -> service.create(USER, REQ), HttpStatus.FORBIDDEN);
        verify(repo, never()).save(any());
    }

    @Test
    void updateCambiaLosDatos() {
        Product p = product(1, true);
        when(repo.findById(1L)).thenReturn(Optional.of(p));
        when(repo.save(p)).thenReturn(p);

        var r = service.update(ADMIN, 1, REQ);

        assertThat(r.name()).isEqualTo("Lápiz");
        assertThat(r.description()).isEqualTo("HB");
    }

    @Test
    void updateSoloAdminYDa404SiNoExiste() {
        status(() -> service.update(USER, 1, REQ), HttpStatus.FORBIDDEN);
        when(repo.findById(9L)).thenReturn(Optional.empty());
        status(() -> service.update(ADMIN, 9, REQ), HttpStatus.NOT_FOUND);
    }

    @Test
    void deactivateMarcaInactivo() {
        Product p = product(1, true);
        when(repo.findById(1L)).thenReturn(Optional.of(p));

        service.deactivate(ADMIN, 1);

        assertThat(p.isActive()).isFalse();
        verify(repo).save(p);
        status(() -> service.deactivate(USER, 1), HttpStatus.FORBIDDEN);
    }
}
