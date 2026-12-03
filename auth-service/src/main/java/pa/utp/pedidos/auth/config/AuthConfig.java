package pa.utp.pedidos.auth.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import pa.utp.pedidos.auth.service.AuthService;

@Configuration
public class AuthConfig {
    private static final Logger log = LoggerFactory.getLogger(AuthConfig.class);

    @Bean
    PasswordEncoder passwordEncoder() { return new BCryptPasswordEncoder(); }

    /** Crea el admin inicial desde el entorno; reintenta mientras User Service termina de arrancar. */
    @Bean
    ApplicationRunner adminInicial(AuthService auth,
                                   @Value("${admin.username}") String username,
                                   @Value("${admin.password}") String password,
                                   @Value("${admin.name}") String name,
                                   @Value("${admin.email}") String email) {
        return args -> {
            if (username.isBlank() || password.isBlank()) {
                log.warn("ADMIN_USERNAME/ADMIN_PASSWORD no definidos: no se crea admin inicial");
                return;
            }
            for (int i = 1; i <= 30; i++) {
                try {
                    log.info(auth.ensureAdmin(username, password, name, email)
                            ? "Admin inicial '{}' creado" : "Admin inicial '{}' ya existe", username);
                    return;
                } catch (Exception e) {
                    log.warn("Admin inicial: intento {}/30 falló ({})", i, e.getMessage());
                    Thread.sleep(2000);
                }
            }
            log.error("No se pudo crear el admin inicial");
        };
    }
}
