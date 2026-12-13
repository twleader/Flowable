package com.example.insurance.nb;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.ObjectMapper;

@Service
class Journal {
    private final String name;
    private final Action action;
    private final ObjectMapper json;
    private final JdbcTemplate db;

    Journal(@Value("${spring.application.name}") String name, Action action,
            ObjectMapper json, JdbcTemplate db) {
        this.name = name;
        this.action = action;
        this.json = json;
        this.db = db;
    }

    @Transactional
    public Note execute(Note c) {
        c.validate();
        if (!c.target().equals(name)) throw new IllegalArgumentException("wrong service");
        var old = db.query("select request_body,response_body from result_log where op_id=?",
                (rs,n) -> {
                    if (!json.readValue(rs.getString(1), Note.class).equals(c))
                        throw new IllegalArgumentException("key reused with different input");
                    return json.readValue(rs.getString(2), Note.class);
                }, c.id());
        if (!old.isEmpty()) return old.getFirst();

        Note answer = c.reply(action.run(c));
        c.verifyReply(answer);
        db.update("insert into result_log values(?,?,?)", c.id(),
                json.writeValueAsString(c), json.writeValueAsString(answer));
        return answer;
    }
}
