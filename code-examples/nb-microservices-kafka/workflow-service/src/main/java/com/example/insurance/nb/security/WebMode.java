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
        // 微服務必須指定且只能指定一種網頁模式；walkthrough 只在基礎專案提供。
        if (active.size() != 1 || env.matchesProfiles("walkthrough"))
            throw new IllegalStateException("Choose only one workflow profile");
        mode = active.getFirst();
        if (!"127.0.0.1".equals(env.getProperty("server.address")))
            throw new IllegalStateException(mode + " requires 127.0.0.1");
    }

    String name() { return mode; }

    // 僅供 demo 與獨立的服務帳號驗證鏈使用。BFF 人員登入保留 Spring Security 的 CSRF 防護。
    static HttpSecurity stateless(HttpSecurity http) {
        return http.csrf(c -> c.disable())
                .requestCache(c -> c.disable())
                .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS));
    }
}
