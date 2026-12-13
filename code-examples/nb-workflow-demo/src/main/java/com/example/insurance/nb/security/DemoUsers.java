package com.example.insurance.nb.security;

import java.util.Map;
import java.util.Set;
import jakarta.servlet.http.HttpServletRequest;
import com.example.insurance.nb.NewBusinessWorkflow.Actor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.http.HttpStatus;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.web.server.ResponseStatusException;

@Configuration(proxyBeanMethods = false)
@Profile("demo & !keycloak & !walkthrough")
public class DemoUsers implements CurrentUserProvider {
    private final HttpServletRequest request;
    private static final Map<String, User> PEOPLE = Map.of(
        "amy", north("amy", "submit", "ops"),
        "ben", north("ben", "uw", "chief"),
        "cara", north("cara", "chief"),
        "dan", User.person("dan", "dan", "/south", Set.of("uw")),
        "eve", north("eve", "med"),
        "finn", north("finn", "fin"),
        "gina", north("gina", "uw"),
        "helen", north("helen", "audit"),
        "docs-service", new User(new Actor("docs_service", Set.of("receive")), "docs-service", "", true)
    );

    DemoUsers(HttpServletRequest request) { this.request = request; }

    private static User north(String name, String... roles) {
        return User.person(name, name, "/north", Set.of(roles));
    }

    @Override public User current() {
        String name = request.getHeader("X-Demo-User");
        if (name == null || !PEOPLE.containsKey(name) || request.getHeader("Authorization") != null)
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);
        return PEOPLE.get(name);
    }

    @Bean SecurityFilterChain demo(HttpSecurity http) {
        return WebMode.stateless(http).authorizeHttpRequests(a -> a
                .requestMatchers("/", "/index.html", "/assets/**", "/mode", "/api/**", "/error").permitAll()
                .anyRequest().denyAll()).build();
    }
}
