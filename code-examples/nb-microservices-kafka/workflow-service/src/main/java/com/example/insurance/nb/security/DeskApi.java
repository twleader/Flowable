package com.example.insurance.nb.security;

import com.example.insurance.nb.ReceiptLab;
import java.util.*;
import org.flowable.common.engine.api.FlowableOptimisticLockingException;
import org.springframework.context.annotation.Profile;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@Profile("demo | keycloak")
public class DeskApi {
    private final WebMode mode;
    private final CurrentUserProvider users;
    private final CaseDesk desk;
    private final ReceiptLab receipts;

    public DeskApi(WebMode mode, CurrentUserProvider users, CaseDesk desk, ReceiptLab receipts) {
        this.mode = mode;
        this.users = users;
        this.desk = desk;
        this.receipts = receipts;
    }

    @GetMapping("/mode") public Map<String, String> mode() { return Map.of("mode", mode.name()); }
    @GetMapping("/api/me") public CurrentUserProvider.User me() { return users.current().human(); }

    @PostMapping("/api/cases")
    @ResponseStatus(HttpStatus.CREATED)
    public Map<String, String> start(@RequestBody CaseDesk.Application input) {
        return Map.of("id", desk.start(input));
    }

    @GetMapping("/api/cases") public List<CaseDesk.Status> mine() { return desk.mine(); }
    @GetMapping("/api/tasks") public List<CaseDesk.Work> tasks() { return desk.inbox(); }

    public record Decision(String choice) {}
    @PostMapping("/api/cases/{id}/tasks/{taskId}/decisions")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void decide(@PathVariable String id, @PathVariable String taskId, @RequestBody Decision input) {
        desk.decide(id, taskId, input.choice());
    }

    @GetMapping("/api/cases/{id}/audit")
    public Map<String, Object> audit(@PathVariable String id) { return desk.audit(id); }

    public record Receipt(String event, String ref) {}
    @PostMapping("/api/receipts")
    @ResponseStatus(HttpStatus.ACCEPTED)
    public Map<String, String> receive(@RequestBody Receipt r) {
        var user = users.current();
        if (!user.machine()) throw new SecurityException();
        user.require("receive");
        if (r.event() == null || r.ref() == null || !r.event().matches("[A-Z0-9-]{1,64}")
                || !r.ref().matches("[A-Z0-9-]{1,64}")) throw new IllegalArgumentException();
        try {
            receipts.accept(r.event(), r.ref());
        } catch (DuplicateKeyException duplicate) {
            if (!receipts.sameEvent(r.event(), r.ref())) throw duplicate;
        }
        return Map.of("state", receipts.apply(r.event()));
    }

    @ExceptionHandler(SecurityException.class) @ResponseStatus(HttpStatus.FORBIDDEN)
    public void denied(jakarta.servlet.http.HttpServletRequest request) {
        System.getLogger("desk").log(System.Logger.Level.WARNING,
                "ACCESS_DENIED actor={0} method={1} endpoint={2}", users.current().actor().id(),
                request.getMethod(), request.getAttribute(
                        org.springframework.web.servlet.HandlerMapping.BEST_MATCHING_PATTERN_ATTRIBUTE));
    }
    @ExceptionHandler(IllegalArgumentException.class) @ResponseStatus(HttpStatus.BAD_REQUEST)
    public void invalid() {}
    @ExceptionHandler({IllegalStateException.class, DuplicateKeyException.class,
            FlowableOptimisticLockingException.class})
    @ResponseStatus(HttpStatus.CONFLICT)
    public void conflict() {}
}
