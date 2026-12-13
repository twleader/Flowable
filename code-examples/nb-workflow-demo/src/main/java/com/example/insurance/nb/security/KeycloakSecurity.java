package com.example.insurance.nb.security;

import java.util.*;
import java.time.Instant;
import org.springframework.core.annotation.Order;
import java.util.stream.Collectors;

import com.example.insurance.nb.NewBusinessWorkflow.Actor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.core.*;
import org.springframework.security.oauth2.jwt.*;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.security.web.SecurityFilterChain;

@Configuration(proxyBeanMethods = false)
@Profile("keycloak & !demo & !walkthrough")
public class KeycloakSecurity implements CurrentUserProvider {
    private static final Set<String> HUMAN = Set.of("submit", "ops", "med", "fin", "uw", "chief", "audit");

    @Bean JwtDecoder decoder(@Value("${nb.issuer}") String issuer, @Value("${nb.jwks}") String keys) {
        var decoder = NimbusJwtDecoder.withJwkSetUri(keys).build();
        OAuth2TokenValidator<Jwt> contract = jwt -> {
            String sub = jwt.getSubject();
            if (jwt.getAudience() != null && jwt.getAudience().contains("nb-api")
                    && jwt.getExpiresAt() != null && jwt.getExpiresAt().isAfter(Instant.now())
                    && "Bearer".equals(jwt.getClaim("typ"))
                    && ("nb-bff".equals(jwt.getClaim("azp")) || "docs-service".equals(jwt.getClaim("azp")))
                    && sub != null && sub.matches("[a-f0-9]{8}(-[a-f0-9]{4}){3}-[a-f0-9]{12}"))
                return OAuth2TokenValidatorResult.success();
            return OAuth2TokenValidatorResult.failure(new OAuth2Error("invalid_token"));
        };
        decoder.setJwtValidator(new DelegatingOAuth2TokenValidator<>(
                JwtValidators.createDefaultWithIssuer(issuer), contract));
        return decoder;
    }

    // 有 Authorization 的 API 一律走服務驗證，不接受人員 Bearer，也不讀取瀏覽器 Session。
    @Bean @Order(1) SecurityFilterChain machine(HttpSecurity http, JwtDecoder decoder) {
        return WebMode.stateless(http)
                .securityMatcher(req -> req.getServletPath().startsWith("/api/")
                        && req.getHeader("Authorization") != null)
                .authorizeHttpRequests(a -> a
                    .requestMatchers(HttpMethod.POST, "/api/receipts").hasAuthority("receive")
                    .anyRequest().denyAll())
                .oauth2ResourceServer(r -> r.jwt(j -> j.decoder(raw -> {
                    var jwt = decoder.decode(raw);
                    if (!"docs-service".equals(jwt.getClaim("azp"))) throw new BadJwtException("Service only");
                    return jwt;
                }).jwtAuthenticationConverter(KeycloakSecurity::convert))).build();
    }

    // 僅採信 nb-api 的 Client Roles，分開人員與服務帳號的權限。
    static JwtAuthenticationToken convert(Jwt jwt) {
        var allowed = "docs-service".equals(jwt.getClaim("azp")) ? Set.of("receive") : HUMAN;
        if (jwt.getClaim("resource_access") instanceof Map<?, ?> clients
                && clients.get("nb-api") instanceof Map<?, ?> api
                && api.get("roles") instanceof List<?> roles) {
            var authorities = roles.stream().filter(String.class::isInstance).map(String.class::cast)
                    .filter(allowed::contains).distinct().map(SimpleGrantedAuthority::new).toList();
            return new JwtAuthenticationToken(jwt, authorities);
        }
        return new JwtAuthenticationToken(jwt, List.of());
    }

    @Override public User current() {
        var auth = SecurityContextHolder.getContext().getAuthentication();
        if (!(auth instanceof JwtAuthenticationToken token) || !auth.isAuthenticated())
            throw new SecurityException();
        Jwt jwt = token.getToken();
        String id = jwt.getSubject().replace("-", "");
        var roles = token.getAuthorities().stream().map(a -> a.getAuthority()).collect(Collectors.toSet());
        if ("docs-service".equals(jwt.getClaim("azp")))
            return new User(new Actor(id, roles), "docs-service", "", true);
        if (!(jwt.getClaim("branches") instanceof List<?> branches) || branches.size() != 1
                || !(branches.getFirst() instanceof String branch)) throw new SecurityException();
        return User.person(id, jwt.getClaimAsString("preferred_username"), branch, roles);
    }
}
