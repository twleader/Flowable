package com.example.insurance.nb.security;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.*;
import org.springframework.http.HttpMethod;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.oauth2.client.registration.*;
import org.springframework.security.oauth2.core.*;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.access.intercept.AuthorizationFilter;
import org.springframework.security.web.header.writers.ReferrerPolicyHeaderWriter.ReferrerPolicy;

@Configuration(proxyBeanMethods = false)
@Profile("keycloak & !demo & !walkthrough")
public class BffConfig {
    @Bean ClientRegistrationRepository registrations(@Value("${nb.issuer}") String issuer,
            @Value("${nb.jwks}") String keys, @Value("${nb.bff-secret}") String secret,
            @Value("${nb.origin}") String origin) {
        if (secret.isBlank() || secret.startsWith("$")) throw new IllegalStateException("Missing BFF secret");
        String base = issuer + "/protocol/openid-connect";
        var client = ClientRegistration.withRegistrationId("keycloak")
                .clientId("nb-bff").clientSecret(secret)
                .clientAuthenticationMethod(ClientAuthenticationMethod.CLIENT_SECRET_BASIC)
                .authorizationGrantType(AuthorizationGrantType.AUTHORIZATION_CODE)
                .clientSettings(ClientRegistration.ClientSettings.builder().requireProofKey(true).build())
                .scope("openid", "profile").userNameAttributeName("sub")
                .redirectUri(origin + "/login/oauth2/code/keycloak")
                .issuerUri(issuer).jwkSetUri(keys)
                .authorizationUri(base + "/auth").tokenUri(base + "/token").build();
        return new InMemoryClientRegistrationRepository(client);
    }

    @Bean SecurityFilterChain browser(HttpSecurity http, BffSession bff, JwtDecoder decoder,
            @Value("${nb.issuer}") String issuer, @Value("${nb.origin}") String origin) {
        // 不把 id_token_hint 放進導向網址。Keycloak 會要求使用者確認單一登出。
        String endSession = issuer + "/protocol/openid-connect/logout?client_id=nb-bff"
                + "&post_logout_redirect_uri=" + URLEncoder.encode(origin + "/", StandardCharsets.UTF_8);
        return http.requestCache(c -> c.disable())
                .headers(h -> h.referrerPolicy(p -> p.policy(ReferrerPolicy.NO_REFERRER)))
                .authorizeHttpRequests(a -> a
                    .requestMatchers("/", "/index.html", "/assets/**", "/mode", "/error").permitAll()
                    .requestMatchers(HttpMethod.POST, "/api/cases").hasAuthority("submit")
                    .requestMatchers(HttpMethod.GET, "/api/cases/*/audit").hasAuthority("audit")
                    .requestMatchers("/api/receipts").denyAll()
                    .requestMatchers("/api/**").authenticated()
                    .anyRequest().denyAll())
                .oauth2Login(o -> o.authorizedClientRepository(bff.clients)
                    .defaultSuccessUrl("/", true)
                    .failureHandler((req,res,ex) -> res.setStatus(401)))
                .addFilterBefore(bff.forApi(decoder), AuthorizationFilter.class)
                .exceptionHandling(e -> e
                    .authenticationEntryPoint((req,res,ex) -> res.setStatus(401))
                    .accessDeniedHandler((req,res,ex) -> res.setStatus(SecurityContextHolder
                            .getContext().getAuthentication() == null ? 401 : 403)))
                .logout(l -> l.logoutUrl("/logout").invalidateHttpSession(true)
                    .deleteCookies("NBSESSION")
                    .logoutSuccessHandler((req,res,auth) -> res.sendRedirect(endSession)))
                .build();
    }
}
