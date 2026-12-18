// config/WebConfig.java
package config;

import controllers.AuthController;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
public class WebConfig implements WebMvcConfigurer {
    private final AuthController auth;

    public WebConfig(AuthController auth) {
        this.auth = auth;
    }

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        // Every data-entry API route requires a valid token.
        registry.addInterceptor(auth)
                .addPathPatterns("/api/data-entry-postgres/**", "/api/data-entry-mongo/**");
    }

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        registry.addResourceHandler("/viewsWebVanilla/**").addResourceLocations("file:viewsWebVanilla/");
    }
}
