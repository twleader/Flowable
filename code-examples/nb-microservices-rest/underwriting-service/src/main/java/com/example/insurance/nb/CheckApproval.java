package com.example.insurance.nb;

import org.springframework.stereotype.Component;

@Component
class CheckApproval implements Action {
    // 第二道檢核只確認分流和核決層級的一致性。人員權限與職務分離在流程服務驗證。
    public String run(Note c) {
        boolean chief = "APPROVED".equals(c.chief());
        boolean valid = switch (c.route()) {
            case "DUAL" -> c.amount() >= 20_000_000L && chief;
            case "MANUAL" -> c.amount() < 20_000_000L && (c.amount() <= 10_000_000L || chief);
            case "STP" -> c.amount() <= 5_000_000L;
            default -> false;
        };
        return valid ? "OK" : "DENIED";
    }
}
