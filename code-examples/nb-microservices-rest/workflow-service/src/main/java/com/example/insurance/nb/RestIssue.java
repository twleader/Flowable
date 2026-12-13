package com.example.insurance.nb;

import java.net.http.HttpClient;
import java.time.Duration;
import java.util.Map;
import org.flowable.engine.delegate.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

@Component("issueDelegate")
class RestIssue implements JavaDelegate {
    private static final Map<String,Integer> PORT = Map.of(
            "application",8182, "underwriting",8183, "policy",8184);
    private final RestClient client;
    private final Dispatch dispatch;

    RestIssue(Dispatch dispatch, @Value("${LAB_KEY}") String key) {
        this.dispatch = dispatch;
        var http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(1)).build();
        var factory = new JdkClientHttpRequestFactory(http);
        factory.setReadTimeout(Duration.ofSeconds(2));
        client = RestClient.builder().requestFactory(factory).defaultHeader("X-Lab-Key",key).build();
    }

    private String call(DelegateExecution e, String op) {
        Note c = dispatch.create(e, op);
        Note reply = client.post().uri("http://127.0.0.1:" + PORT.get(c.target()) + "/commands")
                .header("Idempotency-Key", c.id()).body(c).retrieve().body(Note.class);
        dispatch.applied(e.getProcessInstanceId(), c, reply);
        return reply.result();
    }

    public void execute(DelegateExecution e) {
        if (!call(e, "CHECK").equals("OK")) throw new BpmnError("ISSUE_REFUSED");
        call(e, "RESERVE");
        String result = call(e, "ISSUE");
        if ("REFUSED".equals(result)) {
            call(e, "RELEASE");
            throw new BpmnError("ISSUE_REFUSED");
        }
        e.setVariable("policyNo", result);
    }
}
