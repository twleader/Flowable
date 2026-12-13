package com.example.insurance.nb;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

@Component
class Reservation implements Action {
    private final JdbcTemplate db;
    Reservation(JdbcTemplate db) { this.db = db; }

    public String run(Note c) {
        if (c.op().equals("RESERVE")) {
            db.update("insert into reservation values(?,?,'HELD')", c.no(), c.amount());
            return "HELD";
        }
        int n = db.update("""
                update reservation set state='RELEASED'
                where app_no=? and amount=? and state='HELD'
                """, c.no(), c.amount());
        if (n != 1) throw new IllegalStateException("reservation not held");
        return "RELEASED";
    }
}
