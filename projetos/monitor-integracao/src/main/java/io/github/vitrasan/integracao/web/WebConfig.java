package io.github.vitrasan.integracao.web;

import io.github.vitrasan.integracao.dominio.Recusa;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.HandlerInterceptor;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.ViewControllerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
class WebConfig implements WebMvcConfigurer {

    private final byte[] apiKey;

    WebConfig(@Value("${monitor.api-key}") String apiKey) {
        this.apiKey = apiKey.getBytes(StandardCharsets.UTF_8);
    }

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(new ExigeChave()).addPathPatterns("/api/integracoes", "/api/integracoes/**");
    }

    @Override
    public void addViewControllers(ViewControllerRegistry registry) {
        registry.addRedirectViewController("/docs", "/docs/index.html");
        registry.addRedirectViewController("/docs/", "/docs/index.html");
    }

    private final class ExigeChave implements HandlerInterceptor {
        @Override
        public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
            String enviada = request.getHeader("x-api-key");
            // isEqual leva o mesmo tempo acerte ou erre, e não entrega a chave aos poucos
            if (enviada == null || !MessageDigest.isEqual(apiKey, enviada.getBytes(StandardCharsets.UTF_8))) {
                throw new Recusa(Recusa.Tipo.NAO_AUTORIZADO, "Chave de API ausente ou inválida");
            }
            return true;
        }
    }
}
