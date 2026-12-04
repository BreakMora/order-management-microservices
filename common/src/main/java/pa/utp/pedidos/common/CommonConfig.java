package pa.utp.pedidos.common;

import java.util.List;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.MethodParameter;
import org.springframework.web.bind.support.WebDataBinderFactory;
import org.springframework.web.context.request.NativeWebRequest;
import org.springframework.web.method.support.HandlerMethodArgumentResolver;
import org.springframework.web.method.support.ModelAndViewContainer;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * Registra el handler de errores y permite declarar un parámetro {@link CurrentUser}
 * en los controladores (se lee de X-User-Id / X-User-Role; si faltan, 401).
 * Cada servicio usa scanBasePackages = "pa.utp.pedidos".
 */
@Configuration
public class CommonConfig implements WebMvcConfigurer {

    @Override
    public void addArgumentResolvers(List<HandlerMethodArgumentResolver> resolvers) {
        resolvers.add(new HandlerMethodArgumentResolver() {
            @Override
            public boolean supportsParameter(MethodParameter p) {
                return p.getParameterType() == CurrentUser.class;
            }

            @Override
            public Object resolveArgument(MethodParameter p, ModelAndViewContainer m, NativeWebRequest r,
                                          WebDataBinderFactory f) {
                String id = r.getHeader(CurrentUser.HEADER_ID);
                String role = r.getHeader(CurrentUser.HEADER_ROLE);
                if (id == null || role == null) throw ApiException.unauthorized("Falta la identidad del usuario");
                try {
                    return new CurrentUser(Long.parseLong(id), role);
                } catch (NumberFormatException e) {
                    throw ApiException.unauthorized("Identidad inválida");
                }
            }
        });
    }
}
