# 附錄 A　JDK 25、Gradle 與 Spring Boot 4.1.x 實作手冊

這份附錄對應 [nb-workflow-demo](code-examples/nb-workflow-demo/)。第 1 至 9 章共用這個 Gradle 專案。第 10 章及進階篇另附獨立的多模組專案，請依各章指令建置。Java、XML、SQL、設定檔及測試都在專案中，正文只節錄需要討論的部分。

## A.1 第一次執行

先裝 JDK 25。macOS 可以執行下列指令選取版本，變更只作用於當前終端機工作階段。

```bash
export JAVA_HOME="$(/usr/libexec/java_home -v 25)"
export PATH="$JAVA_HOME/bin:$PATH"
java -version
```

從書稿目錄進入專案，接著使用附在專案裡的 Wrapper。首次執行時，Wrapper 會下載指定版本的 Gradle，接著由 Gradle 下載外掛與 Maven Central 的相依套件。Windows PowerShell 使用 `.\gradlew.bat` 取代 `./gradlew`。

```bash
cd code-examples/nb-workflow-demo
./gradlew --version
./gradlew clean build
./gradlew -q bootRun --args='--spring.profiles.active=walkthrough'
```

建置成功後，開啟 `build/reports/tests/test/index.html` 可以逐項查看結果。示範模式最後應出現 `NB-800 | 終點=issued | 模擬保單=LAB-1`。示範結束就關閉 Spring Context，下一次執行會建立新資料庫。如果偏好從 JAR 啟動，建置後執行下列命令。

```bash
java -jar build/libs/nb-workflow-demo-1.0.0.jar --spring.profiles.active=walkthrough
```

## A.2 實際的建置設定

[settings.gradle.kts](code-examples/nb-workflow-demo/settings.gradle.kts) 指定專案名稱。[build.gradle.kts](code-examples/nb-workflow-demo/build.gradle.kts) 使用 Kotlin DSL，應用程式本身用 Java。以下是完整建置檔。

```kotlin
plugins {
    java
    id("org.springframework.boot") version "4.1.3"
}

group = "com.example.insurance"
version = "1.0.0"

java {
    toolchain.languageVersion = JavaLanguageVersion.of(25)
}

repositories { mavenCentral() }

dependencies {
    implementation(platform(org.springframework.boot.gradle.plugin.SpringBootPlugin.BOM_COORDINATES))
    implementation("org.springframework.boot:spring-boot-starter-jdbc")
    implementation("org.springframework.boot:spring-boot-starter-webmvc")
    implementation("org.springframework.boot:spring-boot-starter-security-oauth2-client")
    implementation("org.springframework.boot:spring-boot-starter-security-oauth2-resource-server")
    implementation("org.flowable:flowable-spring-boot-starter-process:8.0.0")
    runtimeOnly("com.h2database:h2")
    testImplementation("org.springframework.boot:spring-boot-starter-test") {
        exclude(group = "org.mockito")
    }
    testImplementation("org.flowable:flowable-dmn-engine:8.0.0")
    testImplementation("org.flowable:flowable-cmmn-engine:8.0.0")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}

tasks.test {
    useJUnitPlatform()
    systemProperty("user.timezone", "Asia/Taipei")
    systemProperty("junit.jupiter.execution.parallel.enabled", "false")
}

// 僅有建好的前端才會一起包入 JAR。單跑後端或 JUnit 無須 Node.js。
tasks.processResources { from("ui/dist") { into("static") } }
```

`platform` 匯入 Spring Boot 的相依套件版本清單（BOM）。這個專案用真實流程引擎和自行撰寫的核心替身，不需 Mockito，因此在測試相依套件中排除它。這也避免在 JDK 25 下為本例載入不需要的 Java Agent。`tasks.test` 固定時區並停用 JUnit 平行執行，以免同一引擎中的測試互相更動時鐘。

要查 Gradle 解析出的實際版本，從專案目錄執行下列指令。

```bash
./gradlew -q dependencyInsight --dependency org.flowable:flowable-engine --configuration runtimeClasspath
./gradlew -q dependencyInsight --dependency jackson-databind --configuration runtimeClasspath
./gradlew -q dependencyInsight --dependency junit-jupiter --configuration testRuntimeClasspath
./gradlew test --tests '*VersionTest' --rerun-tasks
```

判讀時分開看建置工具 JVM、Java toolchain、測試 JVM 和實際載入的引擎。`java -version` 只顯示目前終端機找到的 Java 版本。用 `./gradlew --version` 看 Gradle 的 JVM，`./gradlew -q javaToolchains` 列出可用的 JDK，再以 `VersionTest` 確認測試 JVM 和實際載入的套件。

若想進一步確認編譯產物，可執行 `javap -verbose build/classes/java/main/com/example/insurance/nb/NbWorkflowApplication.class`。以 Java 25 為目標版本編譯時，類別檔的 `major version` 為 69，可對照 [Java 虛擬機器規格第 4 章](https://docs.oracle.com/javase/specs/jvms/se25/html/jvms-4.html)。

## A.3 執行方式與資料庫

[application.yml](code-examples/nb-workflow-demo/src/main/resources/application.yml) 使用以下設定，只適用本機練習。

```yaml
spring:
  main:
    web-application-type: none
  datasource:
    url: jdbc:h2:mem:nb
    username: sa
    password: ""
flowable:
  database-schema-update: "true"
  history-level: audit
  async-executor-activate: true
logging:
  level:
    root: WARN
---
spring:
  config:
    activate:
      on-profile: "demo | keycloak"
  main:
    web-application-type: servlet
  jackson:
    deserialization:
      fail-on-unknown-properties: true
server:
  address: 127.0.0.1
  port: 8181
```

| 執行方式 | 資料庫 | 誰執行工作 |
|---|---|---|
| `WorkflowLab` 衍生的整合測試、`QuickStartTest` | `nb` | 兩者都關閉背景取件。`WorkflowLab` 另提供時鐘與工作控制方法，`QuickStartTest` 只處理人工任務 |
| `ExecutorTest` | `nb_executor` | 啟用真正的背景執行器，等待非同步出單成功 |
| `walkthrough` | `nb_walkthrough` | [專用設定](code-examples/nb-workflow-demo/src/main/resources/application-walkthrough.yml) 關閉背景取件，示範程式逐步列印再執行 |
| `demo` | `nb_demo` | 本機工作台、模擬使用者、背景工作啟用 |
| `keycloak` | `nb` | BFF 登入與 Session、JWT 驗證、背景工作啟用 |
| `DemoApiTest`、`KeycloakApiTest` | `nb_demo`、`nb_jwt` | 測試使用隨機埠，停用背景工作，依序驗證 HTTP 與流程狀態 |
| `FailureAfterEngineTest` | `tx_probe` | 使用 `demo` 設定但改用獨立資料庫，關閉背景取件，觀察提交與回滾 |
| `DmnRoutingTest` | `nb_dmn` | 測試建立獨立 DMN 引擎，部署與比對核保分流決策表 |
| `CmmnFinanceTest` | `nb_cmmn` | 測試建立獨立 CMMN 引擎，控制調查順序並查詢里程碑與歷史 |

DMN、CMMN 兩個引擎使用 `testImplementation`，模型放在 `src/test/resources/appendices/`。它們只在附錄測試中啟動，打包後的主程式不會載入這兩份模型。

測試與 `walkthrough` 不需要前端建置。要使用 HTTP，請選擇 [demo 設定](code-examples/nb-workflow-demo/src/main/resources/application-demo.yml) 或 [keycloak 設定](code-examples/nb-workflow-demo/src/main/resources/application-keycloak.yml)。兩種模式的啟動指令與 Vue 3 建置方式見[附錄 E](e_keycloak.md)。只有先建立 `ui/dist`，再執行 `bootRun` 或打包 JAR，才會附上工作台。若先前只有 API，請在前端建置完成後重啟 `bootRun`。

## A.4 從業務問題找到原始碼

| 我要改什麼 | 先讀這些檔案 |
|---|---|
| 啟動與逐步示範 | [NbWorkflowApplication](code-examples/nb-workflow-demo/src/main/java/com/example/insurance/nb/NbWorkflowApplication.java)、[Walkthrough](code-examples/nb-workflow-demo/src/main/java/com/example/insurance/nb/Walkthrough.java) |
| 第一份人工待辦、BPMN DI | [simple-nb-underwriting.bpmn20.xml](code-examples/nb-workflow-demo/src/main/resources/processes/simple-nb-underwriting.bpmn20.xml) |
| 核保分流、群組與核決 | [NewBusinessWorkflow](code-examples/nb-workflow-demo/src/main/java/com/example/insurance/nb/NewBusinessWorkflow.java)、[nb-master-process.bpmn20.xml](code-examples/nb-workflow-demo/src/main/resources/processes/nb-master-process.bpmn20.xml) |
| 照會通知 | [ReminderDelegate](code-examples/nb-workflow-demo/src/main/java/com/example/insurance/nb/ReminderDelegate.java)、[schema.sql](code-examples/nb-workflow-demo/src/main/resources/schema.sql) |
| 出單與故障注入 | [IssueDelegate](code-examples/nb-workflow-demo/src/main/java/com/example/insurance/nb/IssueDelegate.java)、[SimulatedCore](code-examples/nb-workflow-demo/src/main/java/com/example/insurance/nb/SimulatedCore.java) |
| 訊息訂閱與收件 | [ReceiptLab](code-examples/nb-workflow-demo/src/main/java/com/example/insurance/nb/ReceiptLab.java)、[receipt-lab.bpmn20.xml](code-examples/nb-workflow-demo/src/main/resources/processes/receipt-lab.bpmn20.xml) |
| 決策表與個案計畫 | [routing.dmn.xml](code-examples/nb-workflow-demo/src/test/resources/appendices/routing.dmn.xml)、[finance.cmmn.xml](code-examples/nb-workflow-demo/src/test/resources/appendices/finance.cmmn.xml) |
| BFF 登入、更新與登出 | [BffConfig](code-examples/nb-workflow-demo/src/main/java/com/example/insurance/nb/security/BffConfig.java)、[BffSession](code-examples/nb-workflow-demo/src/main/java/com/example/insurance/nb/security/BffSession.java)、[啟動腳本](code-examples/nb-workflow-demo/scripts/start-keycloak.sh) |
| 身分來源、權杖、授權 | [CurrentUserProvider](code-examples/nb-workflow-demo/src/main/java/com/example/insurance/nb/security/CurrentUserProvider.java)、[DemoUsers](code-examples/nb-workflow-demo/src/main/java/com/example/insurance/nb/security/DemoUsers.java)、[KeycloakSecurity](code-examples/nb-workflow-demo/src/main/java/com/example/insurance/nb/security/KeycloakSecurity.java)、[CaseDesk](code-examples/nb-workflow-demo/src/main/java/com/example/insurance/nb/security/CaseDesk.java) |
| 工作台與文件平台 | [DeskApi](code-examples/nb-workflow-demo/src/main/java/com/example/insurance/nb/security/DeskApi.java)、[Vue 工作台](code-examples/nb-workflow-demo/ui/src/App.vue)、[文件平台腳本](code-examples/nb-workflow-demo/scripts/receipt.mjs) |
| 時鐘與共用斷言 | [WorkflowLab](code-examples/nb-workflow-demo/src/test/java/com/example/insurance/nb/WorkflowLab.java) |

## A.5 測試地圖

| 測試類別 | 案例數 | 主要驗證 |
|---|---:|---|
| [VersionTest](code-examples/nb-workflow-demo/src/test/java/com/example/insurance/nb/VersionTest.java) | 1 | JDK 25、Flowable 8.0.0、Spring Boot 4.1.3 |
| [QuickStartTest](code-examples/nb-workflow-demo/src/test/java/com/example/insurance/nb/QuickStartTest.java) | 1 | 部署、圖形資料、任務區域變數與歷史 |
| [RoutingTest](code-examples/nb-workflow-demo/src/test/java/com/example/insurance/nb/RoutingTest.java) | 13 | 其中 7 組參數驗證金額邊界，另涵蓋重複送件、會審、權限與錯誤決定 |
| [TimerTest](code-examples/nb-workflow-demo/src/test/java/com/example/insurance/nb/TimerTest.java) | 5 | 提醒、收件、截止瞬間、第二輪與逾期抑制 |
| [IssueTest](code-examples/nb-workflow-demo/src/test/java/com/example/insurance/nb/IssueTest.java) | 4 | 直通件、核心明確拒絕、遺失回覆、死信與受控重送 |
| [ExecutorTest](code-examples/nb-workflow-demo/src/test/java/com/example/insurance/nb/ExecutorTest.java) | 1 | 真實背景執行器取件 |
| [GovernanceTest](code-examples/nb-workflow-demo/src/test/java/com/example/insurance/nb/GovernanceTest.java) | 3 | 新舊版本、交易回滾與歷史證據 |
| [ReceiptTest](code-examples/nb-workflow-demo/src/test/java/com/example/insurance/nb/ReceiptTest.java) | 3 | 早到、晚到、重複與內容衝突 |
| [WalkthroughTest](code-examples/nb-workflow-demo/src/test/java/com/example/insurance/nb/WalkthroughTest.java) | 1 | 雙軌件端到端，覆核後只執行一次出單活動 |
| [GatewayTest](code-examples/nb-workflow-demo/src/test/java/com/example/insurance/nb/GatewayTest.java) | 13 | 三種閘道各四組輸入，另加錯用排他匯合的反例 |
| [DmnRoutingTest](code-examples/nb-workflow-demo/src/test/java/com/example/insurance/nb/DmnRoutingTest.java) | 12 | 九組輸入各驗證路由與原因碼，另驗證缺值、零命中與重疊 |
| [CmmnFinanceTest](code-examples/nb-workflow-demo/src/test/java/com/example/insurance/nb/CmmnFinanceTest.java) | 6 | 直接釐清、兩種調查順序、未知值、結案與撤回 |
| [DemoApiTest](code-examples/nb-workflow-demo/src/test/java/com/example/insurance/nb/security/DemoApiTest.java) | 8 | 共用 HTTP 行為、無效模擬帳號與模式限制 |
| [KeycloakApiTest](code-examples/nb-workflow-demo/src/test/java/com/example/insurance/nb/security/KeycloakApiTest.java) | 19 | 共用 HTTP 行為、換碼、JWT、Session 隔離、CSRF、更新失敗及禁止身分混用 |
| [FailureAfterEngineTest](code-examples/nb-workflow-demo/src/test/java/com/example/insurance/nb/FailureAfterEngineTest.java) | 4 | 受理失敗、同筆與分開提交、獨立交易 |
| **合計** | **94** | 參數化案例分別計數 |

[DeskContract](code-examples/nb-workflow-demo/src/test/java/com/example/insurance/nb/security/DeskContract.java) 的六項測試各在兩個模式執行一次，已計入上表。實際 Keycloak 登入與瀏覽器演練另外執行，不重複計入 JUnit。

## A.6 遇到錯誤，從哪一層開始查？

| 症狀 | 先確認 |
|---|---|
| 找不到符合 Java 25 的 toolchain | 用 `./gradlew -q javaToolchains` 查已偵測的 JDK，檢查 IDE 與終端機環境 |
| 啟動錯誤只有 `Failed to load ApplicationContext` | 往下找第一個具體的模型驗證錯誤、節點 ID 或資料庫錯誤 |
| 查詢結果超過一筆 | 是不是漏了流程實例 ID、任務定義鍵或定義版本？別直接拿第一筆 |
| 測試偶爾抓不到工作 | 檢查背景執行器是否和手動取件競爭，以及是否查了其他測試的案件 |
| 輸出含 `reply lost after issue` | 在 `IssueTest` 這是刻意模擬的失敗。還要看重試及號碼一致的斷言是否通過 |
| 有歷史終點，卻沒有保單號碼 | 先分辨 `declined`、`expired`、`notIssued` 和 `issued`，並排除提醒分支的 `reminderEnd` |
| 重啟之後原案件消失 | 基礎專案使用 H2 記憶體資料庫。要觀察重啟後的案件，請用第 10 章或第 15 章的檔案資料庫，並沿用同一個身分模式與資料目錄 |

[回到目錄](README.md) · [附錄 B　BPMN 2.0 讀圖與建模實務](b_bpmn.md) · [附錄 C　DMN](c_dmn.md) · [附錄 D　CMMN](d_cmmn.md) · [附錄 E　Keycloak 整合](e_keycloak.md)
