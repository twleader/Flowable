package com.example.insurance.nb.security;

import java.net.URI;
import java.net.http.*;
import java.util.*;
import com.example.insurance.nb.ReceiptLab;
import org.flowable.engine.*;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.jdbc.core.JdbcTemplate;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;
import static org.junit.jupiter.api.Assertions.*;

/** 同一組行為契約分別在 demo、keycloak 執行，使用真 HTTP 與嵌入式 Flowable。 */
abstract class DeskContract {
    @LocalServerPort int port;
    @Autowired JdbcTemplate db;
    @Autowired ReceiptLab receipts;
    @Autowired TaskService tasks;
    @Autowired ManagementService jobs;
    @Autowired RuntimeService runtime;
    final HttpClient http = HttpClient.newHttpClient();
    final JsonMapper json = JsonMapper.builder().build();

    abstract void identify(HttpRequest.Builder request, String user) throws Exception;

    HttpResponse<String> send(String name, String path, Object body) throws Exception {
        var request = HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + port + "/api" + path));
        if (name != null) identify(request, name);
        if (body != null) request.header("Content-Type","application/json")
                .POST(HttpRequest.BodyPublishers.ofString(json.writeValueAsString(body)));
        return http.send(request.build(), HttpResponse.BodyHandlers.ofString());
    }
    JsonNode expect(int code, String name, String path, Object body) throws Exception {
        var reply = send(name,path,body);
        assertEquals(code, reply.statusCode(), () -> name + " " + path + " " + reply.body());
        return code == 200 || code == 201 || code == 202 ? json.readTree(reply.body()) : null;
    }

    Map<String,Object> input(String no, long amount) {
        return Map.of("no",no, "amount",amount, "disclosureFlag",true);
    }
    String start(String no, long amount) throws Exception {
        return expect(201,"amy","/cases",input(no,amount)).get("id").asString();
    }
    String task(String id, String step) {
        return tasks.createTaskQuery().processInstanceId(id).taskDefinitionKey(step).singleResult().getId();
    }
    void decide(int code, String user, String id, String taskId, String choice) throws Exception {
        expect(code,user,"/cases/"+id+"/tasks/"+taskId+"/decisions", Map.of("choice",choice));
    }
    Optional<JsonNode> find(String name, String id) throws Exception {
        for (var item : expect(200,name,"/tasks",null))
            if (item.get("id").asString().equals(id)) return Optional.of(item);
        return Optional.empty();
    }

    @Test void startRequiresSubmitAndRejectsForgedIdentity() throws Exception {
        var request = new HashMap<>(input("CHECK",8_000_000L));
        expect(401,null,"/cases",request);
        expect(403,"ben","/cases",request);
        request.put("actor","amy");
        expect(400,"amy","/cases",request);
        assertEquals(0,runtime.createProcessInstanceQuery().processInstanceBusinessKey("CHECK").count());
        assertEquals(0,db.queryForObject("select count(*) from nb_case where application_no='CHECK'",Integer.class));
        start("CHECK",8_000_000L);
        expect(409,"amy","/cases",input("CHECK",9_000_000L));
        assertEquals(1,runtime.createProcessInstanceQuery().processInstanceBusinessKey("CHECK").count());
    }

    @Test void branchAndRolesApplyToReadAndWrite() throws Exception {
        String id = start("BRANCH",8_000_000L);
        String review = task(id,"review");
        for (String user : List.of("dan","amy","cara")) {
            assertTrue(find(user,id).isEmpty());
            decide(403,user,id,review,"APPROVED");
        }
        assertEquals(review,find("gina",id).orElseThrow().get("taskId").asString());
        assertNull(tasks.createTaskQuery().taskId(review).singleResult().getAssignee());
        decide(204,"gina",id,review,"REJECTED");
        decide(409,"gina",id,review,"APPROVED");
    }

    @Test void delegatedLimitIsInclusiveAndReviewerCannotCountersign() throws Exception {
        String at = start("LIMIT",10_000_000L);
        decide(204,"ben",at,task(at,"review"),"APPROVED");
        assertEquals(1,jobs.createJobQuery().processInstanceId(at).count());
        String id = start("ABOVE",10_000_001L);
        String review = task(id,"review");
        assertFalse(find("ben",id).orElseThrow().get("choices").toString().contains("APPROVED"));
        decide(403,"ben",id,review,"APPROVED");
        decide(204,"ben",id,review,"ESCALATE");
        String chief = task(id,"chief");
        assertTrue(find("ben",id).isEmpty());
        decide(403,"ben",id,chief,"APPROVED");
        assertEquals(0,jobs.createJobQuery().processInstanceId(id).count());
        decide(204,"cara",id,chief,"APPROVED");
        assertEquals(1,jobs.createJobQuery().processInstanceId(id).count());
    }

    @Test void dualReviewWithDocumentsAuditAndOnePolicy() throws Exception {
        String id = start("DUAL",20_000_000L);
        decide(403,"finn",id,task(id,"medical"),"CLEAR");
        decide(204,"eve",id,task(id,"medical"),"CLEAR");
        assertTrue(find("ben",id).isEmpty());
        decide(204,"finn",id,task(id,"financial"),"CONCERN");
        String old = task(id,"review");
        decide(204,"ben",id,old,"NEED_DOCS");
        String docs = task(id,"waitDocs");
        decide(403,"ben",id,docs,"RECEIVED");
        assertEquals(2,jobs.createTimerJobQuery().processInstanceId(id).count());
        decide(204,"amy",id,docs,"RECEIVED");
        assertEquals(0,jobs.createTimerJobQuery().processInstanceId(id).count());
        decide(409,"ben",id,old,"APPROVED");
        decide(204,"gina",id,task(id,"review"),"APPROVED");
        String chief = task(id,"chief");
        decide(403,"ben",id,chief,"APPROVED"); // 即使只參與第一輪也不能覆核
        decide(204,"cara",id,chief,"APPROVED");
        jobs.executeJob(jobs.createJobQuery().processInstanceId(id).singleResult().getId());
        assertTrue(expect(200,"amy","/cases",null).toString().contains("LAB-"));
        String audit = "/cases/"+id+"/audit";
        expect(403,"cara",audit,null);
        assertEquals(6,expect(200,"helen",audit,null).get("decisions").size());
        assertEquals(1,db.queryForObject("select count(*) from nb_case where process_id=? and policy_no is not null",
                Integer.class,id));
    }

    @Test void receiptReplayedAfterSubscriptionWakesOnce() throws Exception {
        var event = Map.of("event","E-703","ref","REF-703");
        assertEquals("PENDING",expect(202,"docs-service","/receipts",event).get("state").asString());
        String id = receipts.open("REF-703");
        tasks.complete(task(id,"prepare")); // 測試直接建立等待點，HTTP 未公開通用的完成命令
        assertEquals("APPLIED",expect(202,"docs-service","/receipts",event).get("state").asString());
        String verify = task(id,"verify");
        assertEquals("APPLIED",expect(202,"docs-service","/receipts",event).get("state").asString());
        assertEquals(verify,task(id,"verify"));
        assertTrue(find("amy",id).isEmpty()); // 主流程清單不能混入第 7 章的獨立實驗
    }

    @Test void platformCanOnlyDeliverReceipts() throws Exception {
        var body = Map.of("event","E-701","ref","REF-701");
        expect(403,"amy","/receipts",body);
        expect(403,"docs-service","/cases",input("MACHINE",1L));
        expect(403,"docs-service","/tasks",null);
        for (int i=0;i<2;i++)
            assertEquals("PENDING",expect(202,"docs-service","/receipts",body).get("state").asString());
        expect(409,"docs-service","/receipts",Map.of("event","E-701","ref","REF-702"));
        assertEquals(1,db.queryForObject("select count(*) from lab_inbox where event_id='E-701'",Integer.class));
    }
}
