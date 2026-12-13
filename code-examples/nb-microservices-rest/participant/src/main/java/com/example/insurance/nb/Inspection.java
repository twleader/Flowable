package com.example.insurance.nb;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import java.util.Map;

/** 僅供本機測試程式查核。每次啟動由 lab.py 產生新的共用亂數。 */
@RestController
class Inspection {
    private final JdbcTemplate db;
    private final String key;
    private final Journal journal;

    Inspection(JdbcTemplate db, @Value("${LAB_KEY}") String key, Journal journal) {
        this.db = db; this.key = key; this.journal = journal;
    }

    private void requireKey(String given) {
        if (!key.equals(given)) throw new ResponseStatusException(HttpStatus.FORBIDDEN);
    }

    @GetMapping("/inspect/{no}")
    Map<String, Object> inspect(@RequestHeader("X-Lab-Key") String token, @PathVariable String no) {
        requireKey(token);
        return Map.of("policies", db.queryForObject("select count(*) from policy where app_no=?", Integer.class, no),
                "states", db.queryForList("select state from reservation where app_no=?", String.class, no),
                "results", db.queryForList("select response_body from result_log where op_id like ?",
                        String.class, no + ":%"));
    }

    @PostMapping("/commands")
    Note command(@RequestHeader("X-Lab-Key") String token, @RequestHeader("Idempotency-Key") String id,
                 @RequestBody Note c) throws InterruptedException {
        requireKey(token);
        if (!id.equals(c.id())) throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
        Note reply;
        try { reply = journal.execute(c); }
        catch (IllegalArgumentException | org.springframework.dao.DuplicateKeyException conflict) {
            throw new ResponseStatusException(HttpStatus.CONFLICT);
        }
        // 重現「已經提交，但第一次 HTTP 回覆太晚」。
        if (c.op().equals("ISSUE") && c.no().startsWith("SLOW-") && delayed.add(c.id()))
            Thread.sleep(3500);
        return reply;
    }
    private final java.util.Set<String> delayed = java.util.concurrent.ConcurrentHashMap.newKeySet();
}
