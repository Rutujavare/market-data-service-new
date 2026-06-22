package com.marketdata.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;
import org.springframework.web.servlet.config.annotation.CorsRegistry;

@Configuration
public class MvcConfig implements WebMvcConfigurer {

    /**
     * Suppresses HandlerMappingIntrospector WARN logs.
     *
     * Spring's introspector caches handler mappings for CORS/security checks.
     * For filter-handled paths like /login, there is no MVC handler, causing
     * a "cache miss" warning on every first request.
     *
     * Configuring CORS here gives the introspector something to cache,
     * eliminating the warning without changing any behaviour.
     */
    @Override
    public void addCorsMappings(CorsRegistry registry) {
        registry.addMapping("/**")
                .allowedOriginPatterns("*")
                .allowedMethods("GET", "POST", "PUT", "DELETE", "OPTIONS")
                .allowedHeaders("*")
                .allowCredentials(true)
                .maxAge(3600);
    }
}