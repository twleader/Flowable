package com.example.insurance.nb.security;

import java.net.InetSocketAddress;
import java.net.URI;
import java.net.URLDecoder;
import java.net.http.*;
import java.security.MessageDigest;
import java.util.concurrent.ConcurrentHashMap;
import tools.jackson.databind.json.JsonMapper;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.*;
import com.sun.net.httpserver.HttpServer;
import com.nimbusds.jose.*;
import com.nimbusds.jose.crypto.RSASSASigner;
import com.nimbusds.jose.jwk.*;
import com.nimbusds.jose.jwk.gen.RSAKeyGenerator;
import com.nimbusds.jwt.*;
import org.junit.jupiter.api.*;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.*;
import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = {"flowable.async-executor-activate=false","spring.datasource.url=jdbc:h2:mem:nb_jwt"})
@ActiveProfiles("keycloak")
class KeycloakApiTest extends DeskContract {
    static String issuer;
    static final String TEST_SECRET = UUID.randomUUID().toString();
    record Pending(String user, String nonce, String challenge) {}
    static final Map<String, Pending> codes = new ConcurrentHashMap<>();
    static final JsonMapper mapper = JsonMapper.builder().build();
    static final Map<String,List<String>> ROLES = Map.of(
            "amy",List.of("submit","ops"), "ben",List.of("uw","chief"),
            "cara",List.of("chief"), "dan",List.of("uw"), "eve",List.of("med"),
            "finn",List.of("fin"), "gina",List.of("uw"), "helen",List.of("audit"),
            "docs-service",List.of("receive","submit"), "fake-service",List.of("receive"));
    static RSAKey key;
    static HttpServer jwks;

    // 只有測試公開金鑰，私鑰在記憶體中臨時產生。沒有替換 Spring Security 的解碼器。
    @DynamicPropertySource static void keys(DynamicPropertyRegistry registry) throws Exception {
        key = new RSAKeyGenerator(2048).keyID("lab").generate();
        jwks = HttpServer.create(new InetSocketAddress("127.0.0.1",0),0);
        jwks.createContext("/keys",exchange -> {
            byte[] data = new JWKSet(key.toPublicJWK()).toString().getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().set("Content-Type","application/json");
            exchange.sendResponseHeaders(200,data.length);
            try (var out=exchange.getResponseBody()) { out.write(data); }
        });
        issuer = "http://127.0.0.1:"+jwks.getAddress().getPort();
        // 測試專用的 OIDC 端點。真實的 Spring OAuth2 Login 仍須帶機密、授權碼與 verifier。
        jwks.createContext("/protocol/openid-connect/token", exchange -> {
            int status = 400;
            String body = "{\"error\":\"invalid_grant\"}";
            try {
                String basic = "Basic " + Base64.getEncoder().encodeToString(
                        ("nb-bff:"+TEST_SECRET).getBytes(StandardCharsets.UTF_8));
                var form = params(new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8));
                var grant = codes.remove(form.getOrDefault("code",""));
                String proof = Base64.getUrlEncoder().withoutPadding().encodeToString(MessageDigest
                        .getInstance("SHA-256").digest(form.get("code_verifier").getBytes(StandardCharsets.UTF_8)));
                if (basic.equals(exchange.getRequestHeaders().getFirst("Authorization"))
                        && "authorization_code".equals(form.get("grant_type")) && grant.challenge().equals(proof)) {
                    var now = Instant.now();
                    var id = new SignedJWT(new JWSHeader.Builder(JWSAlgorithm.RS256).keyID("lab").build(),
                            new JWTClaimsSet.Builder().issuer(issuer).subject(subject(grant.user()))
                            .audience("nb-bff").issueTime(Date.from(now))
                            .expirationTime(Date.from(now.plusSeconds(300))).claim("nonce",grant.nonce()).build());
                    id.sign(new RSASSASigner(key));
                    boolean renew = grant.user().equals("refresh-denied");
                    body = mapper.writeValueAsString(Map.of("token_type","Bearer","expires_in",renew ? 5 : 300,
                            "refresh_token",UUID.randomUUID().toString(),
                            "access_token",accessToken(grant.user()),"id_token",id.serialize()));
                    status = 200;
                }
            } catch (Exception invalid) { /* 僅回覆標準錯誤，不記錄授權內容。 */ }
            byte[] data = body.getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().set("Content-Type","application/json");
            exchange.sendResponseHeaders(status,data.length);
            try (var out=exchange.getResponseBody()) { out.write(data); }
        });
        jwks.start();
        registry.add("nb.issuer", () -> issuer);
        registry.add("nb.bff-secret", () -> TEST_SECRET);
        registry.add("nb.jwks", () -> "http://127.0.0.1:"+jwks.getAddress().getPort()+"/keys");
    }
    @AfterAll static void closeKeys() { if (jwks != null) jwks.stop(0); }

    static Map<String,String> params(String query) {
        Map<String,String> result = new HashMap<>();
        for (String pair : query.split("&")) {
            String[] kv = pair.split("=",2);
            result.put(kv[0], URLDecoder.decode(kv[1], StandardCharsets.UTF_8));
        }
        return result;
    }

    static String subject(String user) {
        return UUID.nameUUIDFromBytes(user.getBytes(StandardCharsets.UTF_8)).toString();
    }

    static String accessToken(String user) throws Exception {
        var now = Instant.now();
        var claims = new JWTClaimsSet.Builder().issuer(user.equals("issuer") ? "https://wrong.invalid" : issuer)
                .subject(subject(user.equals("wrong-sub") ? "ben" : user))
                .audience(user.equals("audience") ? "other" : "nb-api")
                .issueTime(Date.from(now.minusSeconds(360)))
                .claim("typ",user.equals("id-token") ? "ID" : "Bearer")
                .claim("azp",user.equals("docs-service") ? "docs-service" : user.equals("client") ? "other" : "nb-bff")
                .claim("preferred_username",user)
                .claim("branches",user.equals("ambiguous") ? List.of("/north","/south")
                        : List.of(user.equals("dan") ? "/south" : "/north"))
                .claim("resource_access",Map.of("other",Map.of("roles",List.of("submit")),
                        "nb-api",Map.of("roles",ROLES.getOrDefault(user,List.of()))));
        if (!user.equals("no-exp"))
            claims.expirationTime(Date.from(now.plusSeconds(user.equals("expired") ? -180 : 300)));
        var jwt = new SignedJWT(new JWSHeader.Builder(JWSAlgorithm.RS256).keyID("lab").build(),claims.build());
        jwt.sign(new RSASSASigner(user.equals("signature") ? new RSAKeyGenerator(2048).generate() : key));
        return jwt.serialize();
    }

    HttpResponse<String> get(String path, String cookie) throws Exception {
        var builder = HttpRequest.newBuilder(URI.create("http://127.0.0.1:"+port+path));
        if (cookie != null) builder.header("Cookie",cookie);
        return http.send(builder.build(),HttpResponse.BodyHandlers.ofString());
    }

    static String cookie(HttpResponse<String> response) {
        return response.headers().allValues("set-cookie").stream()
                .filter(c -> c.startsWith("NBSESSION=")).findFirst().orElseThrow().split(";")[0];
    }

    String login(String user) throws Exception {
        var start = get("/oauth2/authorization/keycloak",null);
        var url = URI.create(start.headers().firstValue("location").orElseThrow());
        var fields = params(url.getRawQuery());
        assertEquals("S256",fields.get("code_challenge_method"));
        assertEquals("nb-bff",fields.get("client_id"));
        String code = UUID.randomUUID().toString();
        codes.put(code,new Pending(user,fields.get("nonce"),fields.get("code_challenge")));
        String callback = "/login/oauth2/code/keycloak?code="+code+"&state="+fields.get("state");
        var result = get(callback,cookie(start));
        assertEquals(302,result.statusCode());
        assertFalse(cookie(start).equals(cookie(result)));
        return cookie(result);
    }

    @Override void identify(HttpRequest.Builder request, String user) throws Exception {
        request.header("X-Demo-User","amy"); // 在 keycloak 模式無法藉此切換身分
        if (user.equals("only-header")) return;
        if (user.equals("docs-service")) {
            request.header("Authorization","Bearer "+accessToken(user));
            return;
        }
        String cookie = login(user);
        request.header("Cookie",cookie);
        if (request.build().uri().getPath().endsWith("/cases")
                || request.build().uri().getPath().endsWith("/receipts")
                || request.build().uri().getPath().endsWith("/decisions")) {
            var csrf = get("/api/csrf",cookie);
            assertEquals(200,csrf.statusCode());
            request.header("X-CSRF-TOKEN",json.readTree(csrf.body()).get("value").asString());
        }
    }

    @Test void deniedRefreshClosesSessionAndNeverFallsBack() throws Exception {
        var session = login("refresh-denied");
        var result = get("/api/me",session);
        assertEquals(401,result.statusCode());
        assertTrue(result.headers().firstValue("X-Session-Expired").isPresent());
        var again = get("/api/me",session);
        assertEquals(401,again.statusCode());
        assertTrue(again.headers().firstValue("X-Session-Expired").isEmpty());
    }

    @Test void humanBearerCannotReplaceSessionEvenWithRealRoles() throws Exception {
        var r = HttpRequest.newBuilder(URI.create("http://127.0.0.1:"+port+"/api/me"))
                .header("Authorization","Bearer "+accessToken("amy")).build();
        assertEquals(401,http.send(r,HttpResponse.BodyHandlers.discarding()).statusCode());
    }

    @Test void csrfBoundToLoginAndNoSharedSessionForSamePerson() throws Exception {
        String first = login("amy");
        String second = login("amy");
        String csrf = json.readTree(get("/api/csrf",first).body()).get("value").asString();
        var request = HttpRequest.newBuilder(URI.create("http://127.0.0.1:"+port+"/logout"))
                .header("Cookie",second).header("X-CSRF-TOKEN",csrf).POST(HttpRequest.BodyPublishers.noBody());
        assertEquals(403,http.send(request.build(),HttpResponse.BodyHandlers.discarding()).statusCode());
        request.setHeader("Cookie",first);
        assertEquals(302,http.send(request.build(),HttpResponse.BodyHandlers.discarding()).statusCode());
        assertEquals(401,get("/api/me",first).statusCode());
        assertEquals(200,get("/api/me",second).statusCode());
    }

    @ParameterizedTest
    @ValueSource(strings={"only-header","issuer","audience","client","signature","expired","no-exp","id-token","wrong-sub"})
    void badCredentialIsUnauthorized(String error) throws Exception {
        expect(401,error,"/tasks",null);
    }

    @Test void rejectWrongRoleSourceOrAmbiguousBranch() throws Exception {
        expect(403,"other-client","/cases",input("OTHER",1L));
        expect(403,"ambiguous","/tasks",null);
        expect(403,"fake-service","/receipts",Map.of("event","E-7","ref","REF-7"));
    }
}
