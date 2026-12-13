package com.example.insurance.nb.security;

import java.net.InetSocketAddress;
import java.net.http.HttpRequest;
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
    static final String ISSUER = "http://127.0.0.1:8180/realms/nb";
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
        jwks.start();
        registry.add("nb.jwks", () -> "http://127.0.0.1:"+jwks.getAddress().getPort()+"/keys");
    }
    @AfterAll static void closeKeys() { if (jwks != null) jwks.stop(0); }

    @Override void identify(HttpRequest.Builder request, String user) throws Exception {
        request.header("X-Demo-User","amy"); // 此標頭在 keycloak 模式永遠不授權
        if (user.equals("only-header")) return;
        var now = Instant.now();
        var claims = new JWTClaimsSet.Builder().issuer(user.equals("issuer") ? "https://wrong.invalid" : ISSUER)
                .subject(UUID.nameUUIDFromBytes(user.getBytes(StandardCharsets.UTF_8)).toString())
                .audience(user.equals("audience") ? "other" : "nb-api")
                .issueTime(Date.from(now.minusSeconds(360)))
                .claim("typ",user.equals("id-token") ? "ID" : "Bearer")
                .claim("azp",user.equals("docs-service") ? "docs-service" : user.equals("client") ? "other" : "nb-desk")
                .claim("preferred_username",user)
                .claim("branches",user.equals("ambiguous") ? List.of("/north","/south")
                        : List.of(user.equals("dan") ? "/south" : "/north"))
                .claim("resource_access",Map.of("other",Map.of("roles",List.of("submit")),
                        "nb-api",Map.of("roles",ROLES.getOrDefault(user,List.of()))));
        if (!user.equals("no-exp"))
            claims.expirationTime(Date.from(now.plusSeconds(user.equals("expired") ? -180 : 300)));
        var jwt = new SignedJWT(new JWSHeader.Builder(JWSAlgorithm.RS256).keyID("lab").build(),claims.build());
        jwt.sign(new RSASSASigner(user.equals("signature") ? new RSAKeyGenerator(2048).generate() : key));
        request.header("Authorization","Bearer "+jwt.serialize());
    }

    @ParameterizedTest
    @ValueSource(strings={"only-header","issuer","audience","client","signature","expired","no-exp","id-token"})
    void badCredentialIsUnauthorized(String error) throws Exception {
        expect(401,error,"/tasks",null);
    }

    @Test void rejectWrongRoleSourceOrAmbiguousBranch() throws Exception {
        expect(403,"other-client","/cases",input("OTHER",1L));
        expect(403,"ambiguous","/tasks",null);
        expect(403,"fake-service","/receipts",Map.of("event","E-7","ref","REF-7"));
    }
}
