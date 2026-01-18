package com.banking.gateway.configs;

import org.springframework.cloud.gateway.filter.ratelimit.KeyResolver;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.ReactiveSecurityContextHolder;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.oauth2.jwt.Jwt;
import reactor.core.publisher.Mono;

@Configuration
public class RateLimiterConfig {

    @Bean
    public KeyResolver userKeyResolver() {
        return exchange ->
                ReactiveSecurityContextHolder.getContext()
                        .map(SecurityContext::getAuthentication)
                        .filter(Authentication::isAuthenticated)
                        .map(auth -> {
                            Object principal = auth.getPrincipal();
                            if (principal instanceof Jwt jwt) {
                                return jwt.getSubject();
                            }
                            return auth.getName();
                        })
                        .defaultIfEmpty("anonymous")
                        .map(Mono::just)
                        .flatMap(mono -> mono);
    }
}
