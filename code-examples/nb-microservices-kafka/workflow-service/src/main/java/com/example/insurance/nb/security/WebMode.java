package com.example.insurance.nb.security;

import java.util.Set;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.Environment;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;

@Configuration(proxyBeanMethods = false)
public class WebMode {
    private final String mode;

    public WebMode(Environment env) {
        var active = Set.of("demo", "keycloak", "walkthrough").stream()
                .filter(env::matchesProfiles).toList();
        if (active.size() != 1 || env.matchesProfiles("walkthrough")) throw new IllegalStateException("Choose only one workflow profile");
        mode = active.isEmpty() ? "none" : active.getFirst();
        if ("demo".equals(mode) && !"127.0.0.1".equals(env.getProperty("server.address")))
            throw new IllegalStateException("demo requires 127.0.0.1");
    }

    String name() { return mode; }

    // 僅示範不使用 Cookie 驗證的 API。改用 Session/Cookie 時必須重設 CSRF 防護。
    static HttpSecurity stateless(HttpSecurity http) {
        return http.csrf(c -> c.disable())
                .requestCache(c -> c.disable())
                .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS));
    }
}
