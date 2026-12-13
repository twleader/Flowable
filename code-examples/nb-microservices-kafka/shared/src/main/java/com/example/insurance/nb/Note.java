package com.example.insurance.nb;

/** v1 封包。每件要保書的每種動作僅允許一次。重送時沿用同一個 ID。 */
public record Note(String id, String no, String op, long amount, String route,
                   String chief, String result) {
    public static Note command(String no, String op, long amount, String route, String chief) {
        return new Note(no + ":" + op + ":1", no, op, amount, route, chief, "REQUEST");
    }

    public String target() {
        return switch (op) {
            case "CHECK" -> "underwriting";
            case "RESERVE", "RELEASE" -> "application";
            case "ISSUE", "QUERY" -> "policy";
            default -> throw new IllegalArgumentException("operation");
        };
    }

    public void validate() {
        if (no == null || !no.matches("[A-Z0-9-]{1,40}") || op == null || amount <= 0
                || route == null || chief == null || result == null
                || !command(no, op, amount, route, chief).equals(this))
            throw new IllegalArgumentException("invalid command");
        target();
    }

    public Note reply(String result) {
        return new Note(id + ":RESULT", no, op, amount, route, chief, result);
    }

    public void verifyReply(Note answer) {
        if (answer == null || answer.result == null || !reply(answer.result).equals(answer))
            throw new IllegalArgumentException("correlation");
        boolean allowed = switch (op) {
            case "CHECK" -> answer.result.equals("OK") || answer.result.equals("DENIED");
            case "RESERVE" -> answer.result.equals("HELD");
            case "RELEASE" -> answer.result.equals("RELEASED");
            case "ISSUE" -> answer.result.equals("REFUSED") || answer.result.equals("LAB-" + no);
            case "QUERY" -> answer.result.equals("UNKNOWN") || answer.result.equals("REFUSED")
                    || answer.result.equals("LAB-" + no);
            default -> false;
        };
        if (!allowed) throw new IllegalArgumentException("unexpected result");
    }
}
