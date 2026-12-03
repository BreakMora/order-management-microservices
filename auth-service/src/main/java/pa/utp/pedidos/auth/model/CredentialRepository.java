package pa.utp.pedidos.auth.model;

import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CredentialRepository extends JpaRepository<Credential, Long> {
    Optional<Credential> findByUsername(String username);

    Optional<Credential> findByUserId(Long userId);

    boolean existsByUsername(String username);
}
