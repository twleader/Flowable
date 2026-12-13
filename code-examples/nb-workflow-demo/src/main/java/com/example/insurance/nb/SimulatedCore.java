package com.example.insurance.nb;

import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;
import org.springframework.stereotype.Component;

/** 模擬另一個系統。本機記憶體不跟著 Spring 交易回滾，也無法跨重啟保存。 */
@Component
public class SimulatedCore {
    private final AtomicLong serial = new AtomicLong();
    private final Map<String, String> policies = new ConcurrentHashMap<>();
    private final Set<String> refuse = ConcurrentHashMap.newKeySet();
    private final Set<String> dropReply = ConcurrentHashMap.newKeySet();

    String issue(String key) {
        if (refuse.contains(key)) throw new Refused();
        String policy = policies.computeIfAbsent(key, k -> "LAB-" + serial.incrementAndGet());
        if (dropReply.remove(key)) throw new IllegalStateException("reply lost after issue");
        return policy;
    }

    void refuse(String key) { refuse.add(key); }
    void loseReplyOnce(String key) { dropReply.add(key); }
    String lookup(String key) { return policies.get(key); }
    static class Refused extends RuntimeException {}
}
