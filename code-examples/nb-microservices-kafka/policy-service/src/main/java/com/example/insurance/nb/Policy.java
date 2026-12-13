package com.example.insurance.nb;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import tools.jackson.databind.ObjectMapper;

@Component
class Policy implements Action {
    private final JdbcTemplate db;
    private final ObjectMapper json;
    Policy(JdbcTemplate db, ObjectMapper json) { this.db = db; this.json = json; }

    public String run(Note c) {
        if (c.op().equals("QUERY")) {
            var rows = db.query("select response_body from result_log where op_id=?",
                    (rs,n) -> json.readValue(rs.getString(1), Note.class), c.no() + ":ISSUE:1");
            return rows.isEmpty() ? "UNKNOWN" : rows.getFirst().result();
        }
        // 只有教學用的保單服務能宣告明確拒絕。此分支不會新增保單。
        if (c.no().startsWith("REFUSE-")) return "REFUSED";
        String number = "LAB-" + c.no();
        db.update("insert into policy values(?,?,?)", c.no(), c.amount(), number);
        return number;
    }
}
