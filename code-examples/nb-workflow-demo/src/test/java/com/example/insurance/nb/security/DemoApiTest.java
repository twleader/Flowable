package com.example.insurance.nb.security;

import java.net.http.HttpRequest;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.env.MockEnvironment;
import org.springframework.test.context.ActiveProfiles;
import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = "flowable.async-executor-activate=false")
@ActiveProfiles("demo")
class DemoApiTest extends DeskContract {
    @Override void identify(HttpRequest.Builder request, String user) {
        request.header("X-Demo-User", user);
    }

    @Test void unknownNameDenied() throws Exception { expect(401,"unknown","/tasks",null); }

    @Test void rejectMixedModesAndNonLocalDemo() {
        var env = new MockEnvironment().withProperty("server.address","127.0.0.1");
        for (var other : new String[]{"demo","walkthrough"}) {
            env.setActiveProfiles("keycloak",other);
            assertThrows(IllegalStateException.class,() -> new WebMode(env));
        }
        env.setActiveProfiles("demo");
        env.setProperty("server.address","0.0.0.0");
        assertThrows(IllegalStateException.class,() -> new WebMode(env));
    }
}
