package com.example.insurance.nb;

import java.time.Instant;
import java.util.Date;
import org.flowable.engine.delegate.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Component("sendCommand")
class SendCommand implements JavaDelegate {
    private final Bus bus;
    private final Dispatch dispatch;
    private final long delay;

    SendCommand(Bus bus, Dispatch dispatch, @Value("${lab.timeout:60}") long delay) {
        this.bus=bus; this.dispatch=dispatch; this.delay=delay;
    }

    public void execute(DelegateExecution e) {
        String op = switch (e.getCurrentActivityId()) {
            case "issue" -> "CHECK";
            case "reserve" -> "RESERVE";
            case "requestIssue" -> "ISSUE";
            case "queryPolicy" -> "QUERY";
            case "release" -> "RELEASE";
            default -> throw new IllegalArgumentException("unknown step");
        };
        var c = dispatch.create(e, op);
        if (op.equals("ISSUE")) e.setVariable("queryAt", Date.from(Instant.now().plusSeconds(delay)));
        bus.enqueue(c.target(), c);
    }
}
