# Flowable 8 實戰入門

**從壽險新契約流程設計到微服務與事件驅動架構**

核保人員按下「核准」，案件就算完成了嗎？高保額案件可能還要等主管覆核。即使主管已同意，保單核心也可能已經出單，工作台卻還沒收到回覆。本書帶你沿著流程圖讀 Java 程式，用測試結果判斷案件究竟走到了哪一步。

本書範例採用 Flowable 8.0.0、Spring Boot 4.1.3、JDK 25、Gradle 9.3.1 與 Vue 3.5.47。第 1～4 章學基礎，第 5～8 章用工作台追蹤案件，第 9～10 章探討本地交易與跨服務呼叫。**讀完第 10 章即可完成基本訓練。** 第 11～15 章是 Kafka 進階選讀。

## 閱讀路線

| 章節 | 讀完可以回答的問題 |
|---|---|
| [第 1 章　從一張要保書認識 BPMN、DMN 與 CMMN](1_flowable.md) | 流程、決策、個案管理的分界在哪裡？ |
| [第 2 章　用 Flowable 8 跑完第一張要保書](2.md) | 如何確認實際執行的引擎、部署 XML、找到待辦與歷史？ |
| [第 3 章　分流、雙軌會審與核決權限](3.md) | 財務先完成，醫務還沒交件，主管能否核准？ |
| [第 4 章　照會補件的兩個時鐘](4.md) | 到期後仍有待辦，還能收件嗎？ |
| [第 5 章　核准以後，怎麼知道只出了一張保單？](5.md) | 出單成功但回覆遺失，重試會不會產生第二張？ |
| [第 6 章　改版、稽核與事故查核](6.md) | 流程改版後，怎麼解釋舊案及處理死信？ |
| [第 7 章　文件比流程早到，怎麼接住回覆？](7.md) | 如何區分訊息重送、舊輪回覆和這次補件？ |
| [第 8 章　親手追蹤一件新契約](8.md) | 怎麼把六次人工決定、兩次核保和一次出單串起來？ |
| [第 9 章　Flowable 與 Spring 交易管理實戰](9.md) | 流程已完成任務，最後一行 SQL 才失敗，待辦還在嗎？ |
| [第 10 章　Flowable 在微服務架構中的應用](10.md) | 遠端已出單、本地沒收到結果，重試會發生什麼事？ |
| [第 11 章　從同步呼叫走向事件驅動架構](11.md) | 停機半小時，怎麼接住 3,000 件已核准的新契約？ |
| [第 12 章　Flowable 與 Kafka 整合實戰](12.md) | 如何讓正確的等待點收到出單回覆？ |
| [第 13 章　可靠訊息傳遞與資料一致性](13.md) | 當機前一刻已發送，為什麼重啟後還要再送一次？ |
| [第 14 章　Saga 與分散式交易](14.md) | 哪些結果足以釋回已保留的額度？ |
| [第 15 章　微服務架構下的壽險新契約完整實作](15.md) | 從七人操作劇本到十二個驗收情境，怎麼查證？ |
| [附錄 A　JDK 25、Gradle 與 Spring Boot 4.1.x 實作手冊](a_gradle_spring_boot_4_1_x.md) | 如何重現各章結果？ |
| [附錄 B　BPMN 2.0 讀圖與建模實務](b_bpmn.md) | 圖上的圈、線、菱形與 XML 如何對照？ |
| [附錄 C　DMN 決策建模與核保分流](c_dmn.md) | 如何把核保分流寫成決策表，找出規則重疊與漏判？ |
| [附錄 D　CMMN 個案管理與財務特案調查](d_cmmn.md) | 如何依證據啟動調查？為什麼待辦清空後個案可能還沒結束？ |
| [附錄 E　Flowable 8 與 Keycloak 身分驗證及權限控管實戰](e_keycloak.md) | BFF 如何保管權杖？主管為何不能覆核自己的案件？ |
| [附錄 F　Apache Kafka 基礎與開發環境建置](f_kafka.md) | 如何啟動 Kafka、讀取練習訊息與觀察消費進度？ |
| [附錄 G　微服務常用設計模式與名詞解釋](g_patterns.md) | 重試、重播、回滾和補償如何區分？ |

## 從哪一套程式開始？

三個專案各自附 Gradle Wrapper 與 Vue 工作台。建議每次只啟動一套，沿用同一個教學 Realm。`demo` 與 `keycloak` 是身分模式，和選用哪一種服務架構分開決定。

| 篇別 | 章節及專案 | 建議先跑 |
|---|---|---|
| 第一篇　基礎 | 1～4　[nb-workflow-demo](code-examples/nb-workflow-demo/) | 第 2 章的最小流程 |
| 第二篇　實作 | 5～8　沿用基礎專案 | 第 8 章的多人會審 |
| 第三篇　企業實務 | 9　沿用基礎專案，10　[REST 專案](code-examples/nb-microservices-rest/) | 先讓 SQL 失敗，再讓 HTTP 逾時 |
| 第四篇　進階選讀 | 11～15　[Kafka 專案](code-examples/nb-microservices-kafka/) | 先送一筆訊息，再跑完整故障測試 |

第 1～9 章的命令列與 JUnit 不需要外部伺服器。第 10 章開始用 Python 3.10 以上啟動多個 Java 程序。從第 11 章起，Kafka 實驗另需 Docker 與 Compose。三套工作台都可在本機模擬人員，也可選擇 Keycloak 26.8.2 實際登入。後者由 Spring Boot BFF 向 Keycloak 換取與更新權杖。瀏覽器會隨同源請求帶上工作階段（Session）Cookie。Vue 送出異動時，還會附上防止跨站請求偽造（CSRF）的驗證值。

## 先看一次執行結果

從本目錄開啟終端機，選用 JDK 25，在 macOS 或 Linux 執行下列命令。首次建置需連線下載相依套件。Windows 使用 `gradlew.bat`。

```bash
cd code-examples/nb-workflow-demo
./gradlew -q bootRun --args='--spring.profiles.active=walkthrough'
./gradlew clean build
```

第一個 Gradle 命令以虛構案件 `NB-800` 跑完雙軌會審、補件、主管覆核與模擬出單。第二個命令會建置專案並執行 94 個測試案例。要從頭學，建議先讀第 1 章，對照附錄 B 讀圖，再從第 2 章的最小流程開始。

## 選一種身分來源，走同一個新契約流程

從 `nb-workflow-demo` 根目錄操作。只執行第 2 章的 curl 範例時，可略過前端建置。要開啟 Vue 工作台，先安裝 Node.js 22.21.0，再執行下列指令。

```bash
(cd ui && npm ci && npm run build)
./gradlew bootRun --args='--spring.profiles.active=demo'
```

開啟 `http://127.0.0.1:8181/`，用 Amy 受理，依[第 8 章](8.md)切換帳號演練。`demo` 沒有登入驗證，只供本機使用。換成實際登入時，先停止後端，確認 Docker 已啟動，再執行下列命令。若直接用 JDK 25 執行 Keycloak，第一行請改用[附錄 E](e_keycloak.md)的方式 B。

```bash
./scripts/start-keycloak.sh
./gradlew bootRun --args='--spring.profiles.active=keycloak'
```

網址相同。使用 `amy` 與本機練習密碼 `Local-NB-25!` 登入。兩個模式共用流程和授權檢查，不能同時啟動。基礎專案的後端每次重新啟動都會重建 H2 記憶體資料庫，請勿輸入真實資料。第 7 章另附 `node scripts/receipt.mjs`，可以從同一個專案測試文件平台身分。

## 本書的範圍

主流程以 Java 分流，由 BPMN 協調工作。附錄 C 和 D 另以 Flowable 8 的 DMN 與 CMMN 引擎執行獨立實驗，可用 `./gradlew test --tests '*DmnRoutingTest' --tests '*CmmnFinanceTest'` 單獨重現。這三個引擎實驗使用 H2 記憶體資料庫。第 10 章起，各服務使用獨立的 H2 檔案。所有身分、金額、時限、規則和案件都是教學設定。沒有連接真實保單核心、收費、文件平台或通知服務。

[範例專案](code-examples/nb-workflow-demo/) · [測試範圍與重現方法](測試範圍與重現方法.md)
