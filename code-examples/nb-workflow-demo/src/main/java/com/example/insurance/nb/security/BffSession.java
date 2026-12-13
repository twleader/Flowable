package com.example.insurance.nb.security;

import java.io.IOException;
import java.time.Duration;
import java.util.Map;
import jakarta.servlet.*;
import jakarta.servlet.http.*;
import org.springframework.context.annotation.Profile;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.client.*;
import org.springframework.security.oauth2.client.authentication.OAuth2AuthenticationToken;
import org.springframework.security.oauth2.client.web.HttpSessionOAuth2AuthorizedClientRepository;
import org.springframework.security.oauth2.core.OAuth2AuthorizationException;
import org.springframework.security.oauth2.jwt.*;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.filter.OncePerRequestFilter;
import org.springframework.web.client.RestClientException;

/** 登入權杖只存在這次登入的伺服器端 Session。 */
@RestController
@Profile("keycloak & !demo & !walkthrough")
public class BffSession {
    final HttpSessionOAuth2AuthorizedClientRepository clients = new HttpSessionOAuth2AuthorizedClientRepository();
    private final RefreshTokenOAuth2AuthorizedClientProvider refresh = new RefreshTokenOAuth2AuthorizedClientProvider();

    public BffSession() { refresh.setClockSkew(Duration.ofSeconds(30)); }

    @GetMapping("/api/csrf")
    public Map<String,String> csrf(CsrfToken csrf) {
        return Map.of("value", csrf.getToken());
    }

    private Jwt access(HttpServletRequest req, HttpServletResponse res, OAuth2AuthenticationToken login,
                       JwtDecoder decoder) {
        var session = req.getSession(false);
        if (session == null) throw new JwtException("Missing session");
        // 單一 JVM 的教學版。多個分頁同時發要求時，鎖內重新讀取並只更新一次。
        synchronized (session) {
            OAuth2AuthorizedClient client = clients.loadAuthorizedClient("keycloak", login, req);
            if (client == null) throw new JwtException("Missing client");
            var context = OAuth2AuthorizationContext.withAuthorizedClient(client).principal(login).build();
            var updated = refresh.authorize(context);
            var effective = updated == null ? client : updated;
            var jwt = decoder.decode(effective.getAccessToken().getTokenValue());
            if (!login.getName().equals(jwt.getSubject()) || !"nb-bff".equals(jwt.getClaim("azp")))
                throw new JwtException("Unexpected identity");
            if (updated != null) {
                clients.saveAuthorizedClient(updated, login, req, res);
                System.getLogger("nb.bff").log(System.Logger.Level.INFO, "BFF_REFRESH_OK");
            }
            return jwt;
        }
    }

    OncePerRequestFilter forApi(JwtDecoder decoder) {
        return new OncePerRequestFilter() {
            @Override protected boolean shouldNotFilter(HttpServletRequest req) {
                return !req.getServletPath().startsWith("/api/");
            }

            @Override protected void doFilterInternal(HttpServletRequest req, HttpServletResponse res,
                    FilterChain chain) throws ServletException, IOException {
                var original = SecurityContextHolder.getContext();
                if (!(original.getAuthentication() instanceof OAuth2AuthenticationToken login)) {
                    res.setStatus(401);
                    return;
                }
                Jwt jwt;
                try {
                    jwt = access(req, res, login, decoder);
                } catch (JwtException | OAuth2AuthorizationException | RestClientException | IllegalStateException invalid) {
                    SecurityContextHolder.clearContext();
                    var session = req.getSession(false);
                    if (session != null) session.invalidate();
                    res.setHeader("X-Session-Expired", "true");
                    res.setStatus(401);
                    return;
                }
                // 本次 API 使用已驗證的業務角色，不改寫 Session 內的 OIDC 身分。
                var current = SecurityContextHolder.createEmptyContext();
                current.setAuthentication(KeycloakSecurity.convert(jwt));
                SecurityContextHolder.setContext(current);
                try { chain.doFilter(req, res); }
                finally { SecurityContextHolder.setContext(original); }
            }
        };
    }
}
