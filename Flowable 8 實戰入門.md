<a id="top"></a>

# Flowable 8 實戰入門

**從壽險新契約流程設計到微服務與事件驅動架構**

核保人員按下「核准」，案件就算完成了嗎？高保額案件可能還要等主管覆核。即使主管已同意，保單核心也可能已經出單，工作台卻還沒收到回覆。本書帶你沿著流程圖讀 Java 程式，用測試結果判斷案件究竟走到了哪一步。

本書範例採用 Flowable 8.0.0、Spring Boot 4.1.3、JDK 25、Gradle 9.3.1 與 Vue 3.5.47。第 1～4 章學基礎，第 5～8 章用工作台追蹤案件，第 9～10 章探討本地交易與跨服務呼叫。**讀完第 10 章即可完成基本訓練。** 第 11～15 章是 Kafka 進階選讀。

## 閱讀路線

| 章節 | 讀完可以回答的問題 |
|---|---|
| [第 1 章　從一張要保書認識 BPMN、DMN 與 CMMN](#chapter1) | 流程、決策、個案管理的分界在哪裡？ |
| [第 2 章　用 Flowable 8 跑完第一張要保書](#chapter2) | 如何確認實際執行的引擎、部署 XML、找到待辦與歷史？ |
| [第 3 章　分流、雙軌會審與核決權限](#chapter3) | 財務先完成，醫務還沒交件，主管能否核准？ |
| [第 4 章　照會補件的兩個時鐘](#chapter4) | 到期後仍有待辦，還能收件嗎？ |
| [第 5 章　核准以後，怎麼知道只出了一張保單？](#chapter5) | 出單成功但回覆遺失，重試會不會產生第二張？ |
| [第 6 章　改版、稽核與事故查核](#chapter6) | 流程改版後，怎麼解釋舊案及處理死信？ |
| [第 7 章　文件比流程早到，怎麼接住回覆？](#chapter7) | 如何區分訊息重送、舊輪回覆和這次補件？ |
| [第 8 章　親手追蹤一件新契約](#chapter8) | 怎麼把六次人工決定、兩次核保和一次出單串起來？ |
| [第 9 章　Flowable 與 Spring 交易管理實戰](#chapter9) | 流程已完成任務，最後一行 SQL 才失敗，待辦還在嗎？ |
| [第 10 章　Flowable 在微服務架構中的應用](#chapter10) | 遠端已出單、本地沒收到結果，重試會發生什麼事？ |
| [第 11 章　從同步呼叫走向事件驅動架構](#chapter11) | 停機半小時，怎麼接住 3,000 件已核准的新契約？ |
| [第 12 章　Flowable 與 Kafka 整合實戰](#chapter12) | 如何讓正確的等待點收到出單回覆？ |
| [第 13 章　可靠訊息傳遞與資料一致性](#chapter13) | 當機前一刻已發送，為什麼重啟後還要再送一次？ |
| [第 14 章　Saga 與分散式交易](#chapter14) | 哪些結果足以釋回已保留的額度？ |
| [第 15 章　微服務架構下的壽險新契約完整實作](#chapter15) | 從七人操作劇本到十二個驗收情境，怎麼查證？ |
| [附錄 A　JDK 25、Gradle 與 Spring Boot 4.1.x 實作手冊](#appendix-a) | 如何重現各章結果？ |
| [附錄 B　BPMN 2.0 讀圖與建模實務](#appendix-b) | 圖上的圈、線、菱形與 XML 如何對照？ |
| [附錄 C　DMN 決策建模與核保分流](#appendix-c) | 如何把核保分流寫成決策表，找出規則重疊與漏判？ |
| [附錄 D　CMMN 個案管理與財務特案調查](#appendix-d) | 如何依證據啟動調查？為什麼待辦清空後個案可能還沒結束？ |
| [附錄 E　Flowable 8 與 Keycloak 身分驗證及權限控管實戰](#appendix-e) | BFF 如何保管權杖？主管為何不能覆核自己的案件？ |
| [附錄 F　Apache Kafka 基礎與開發環境建置](#appendix-f) | 如何啟動 Kafka、讀取練習訊息與觀察消費進度？ |
| [附錄 G　微服務常用設計模式與名詞解釋](#appendix-g) | 重試、重播、回滾和補償如何區分？ |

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

開啟 `http://127.0.0.1:8181/`，用 Amy 受理，依[第 8 章](#chapter8)切換帳號演練。`demo` 沒有登入驗證，只供本機使用。換成實際登入時，先停止後端，確認 Docker 已啟動，再執行下列命令。若直接用 JDK 25 執行 Keycloak，第一行請改用[附錄 E](#appendix-e)的方式 B。

```bash
./scripts/start-keycloak.sh
./gradlew bootRun --args='--spring.profiles.active=keycloak'
```

網址相同。使用 `amy` 與本機練習密碼 `Local-NB-25!` 登入。兩個模式共用流程和授權檢查，不能同時啟動。基礎專案的後端每次重新啟動都會重建 H2 記憶體資料庫，請勿輸入真實資料。第 7 章另附 `node scripts/receipt.mjs`，可以從同一個專案測試文件平台身分。

## 本書的範圍

主流程以 Java 分流，由 BPMN 協調工作。附錄 C 和 D 另以 Flowable 8 的 DMN 與 CMMN 引擎執行獨立實驗，可用 `./gradlew test --tests '*DmnRoutingTest' --tests '*CmmnFinanceTest'` 單獨重現。這三個引擎實驗使用 H2 記憶體資料庫。第 10 章起，各服務使用獨立的 H2 檔案。所有身分、金額、時限、規則和案件都是教學設定。沒有連接真實保單核心、收費、文件平台或通知服務。

[範例專案](code-examples/nb-workflow-demo/) · [測試範圍與重現方法](#checks)

---

<a id="chapter1"></a>

# 第 1 章　從一張要保書認識 BPMN、DMN 與 CMMN

假設你負責把壽險公司的新契約作業改成一套系統。訪談第一天，你拿到一張保額新臺幣兩千萬元的要保書。作業主管、商品人員與資深核保員各說了一段話。

> **作業主管**　「這件要送醫務和財務兩邊看。順序隨他們，兩邊都交回來，核保員才能簽。核保員同意之後，還要送主管覆核。」
>
> **商品人員**　「為什麼這件要兩邊看？因為專案設定的門檻是兩千萬元，剛好等於也算。明年要是改門檻，兩個部門的作業順序不會跟著改。」
>
> **資深核保員**　「財務資料如果有疑義，要看疑義出在哪裡。有時補一份證明就夠，有時要再訪談，有時兩件事都得做。你要我現在就列出每件案子的固定順序，我列不出來。」

這三段話可以分別畫成**流程模型、決策模型、個案模型**。它們描述同一件事的不同面向。Flowable 是能讀取這些模型並管理執行狀態的軟體。這本書先讓你學會區分三種需求，再用 Flowable 8 的流程引擎，實作作業主管描述的流程。

## 1.1 三種模型各自回答什麼？

| 標準 | 中文與英文全名 | 從這張要保書提出的問題 | 會得到什麼 |
|---|---|---|---|
| **BPMN** | 業務流程模型與標記法，Business Process Model and Notation | 哪些工作要並行？何時才能覆核？ | 一張流程圖，描述工作、等待、分支與結束 |
| **DMN** | 決策模型與標記法，Decision Model and Notation | 給定保額與告知旗標，這件該走哪種審查？ | 一個可求值的決策，例如輸出 `DUAL`（雙軌會審） |
| **CMMN** | 個案管理模型與標記法，Case Management Model and Notation | 新資料進來之後，可以做哪些調查？還缺什麼才能結案？ | 一份個案計畫，列出工作、啟動條件與里程碑 |

「模型」是人和系統共同理解的規格。「標記法」是表達規格的符號與規則。「引擎」負責依可執行模型建立任務、評估條件或記住目前進度。把三者分清楚，就知道一張圖可以拿來討論，也知道離真正上線還需要哪些程式。

本章所有保額、條件和期限都是虛構的練習規格，方便反覆測試。書中「進件」指受理一份要保申請，「核保」指評估是否接受及承保條件，「照會」指要求釐清或補交資料，「覆核」指另一位有權人員再次審查，「出單」則由模擬核心建立保單號碼。

## 1.2 BPMN 從工作順序開始

先把作業主管那段話拆成動作。收到要保書後，確認分流結果。雙軌件要同時開出兩份工作，兩份都完成才能繼續。一般人工件則直接交給核保員。試著用手指從左邊的細圓圈出發。

![一般人工件走上方路徑，雙軌件分成醫務和財務，匯合後才交給核保員](figures/b04-join.svg)

讀圖時，先辨認節點，再沿著箭頭往下走。圓圈代表事件。圓角矩形代表工作。菱形內的 X 在這裡表示擇一。菱形內的加號，前一個負責分成兩路，後一個負責等待兩路到齊。實線箭頭指出流程往哪裡走。這張圖只畫了兩條需要人工處理的路，主管覆核和其他出口在後文展開。

把圖上的加號換成其他符號，意思就會改變。假如醫務和財務各有一個獨立的送審條件，三種符號的差異如下。

| 菱形記號 | 分流時怎麼選 | 匯合時怎麼等 | 適合的要求 |
|---|---|---|---|
| **× 排他** | 只選一條 | 有一條到就往下走，不同步 | 選一個主責單位 |
| **＋ 並行** | 所有出口都走 | 本例兩份都要到 | 每件固定要醫務與財務意見 |
| **○ 包容** | 成立的條件都走 | 只等本次還可能抵達的分支 | 只需醫務就送醫務，兩者都需要就兩邊都送 |

兩個條件都成立時，Flowable 的排他閘道依 XML 中的連線順序，選擇第一條符合條件的路。並行和包容此時都會開兩份工作。要區分後兩者，把財務條件改成不成立。並行仍開兩份，包容只開醫務。若一個條件都不成立，排他與包容都要考慮預設出口。附錄 B 有完整的四組輸入實驗。

現在讓財務先完成，醫務還沒交回來。財務那條路停在第二個加號，醫務仍有一份待辦。等醫務交回來，核保員才收到一份工作。**BPMN 要表達的是這種等待關係。** 若醫務與財務只需要任一方先完成，現在這張圖就不符合需求。

流程還能表達「等七天」「從哪一關退回」「外部拒絕時改由誰處理」。Flowable 從 BPMN XML 讀到這些節點和連線，將執行進度保存到資料庫。一次進件可跨越好幾天、由不同人接手。畫圖時先抓住人員交接、等待和例外，細部欄位檢核留給程式。想先認識完整圖例，可翻到 [附錄 B](#appendix-b)。

## 1.3 DMN 從一個需要答案的問題開始

回到第一個菱形。它必須知道這張要保書屬於哪種審查。作業主管知道雙軌件該怎麼走，商品人員才知道哪一件算雙軌。把這項判斷獨立出來，可以先用一張表跟商品人員確認。

讀決策模型時，可以先找出要回答的問題，再列出回答所需的資料。先看決策需求圖（Decision Requirements Diagram，DRD）的概念。下列箭頭代表「提供決策所需的資訊」，和 BPMN 的「工作完成後往下一步」含義不同。

```text
保額（新臺幣元） ──────┐
                      ├─→ 決策「審查方式」（本例結果為 DUAL）
告知是否需要人工檢視 ──┘
```

決策可以再用決策表表達。一列是一條規則，左邊是輸入條件，右邊是輸出。假設已排除不完整的資料，下面是以中文呈現的規則，並非可直接部署的 DMN 檔。

| 規則 | 保額 | 需要人工檢視告知 | 審查方式 |
|---|---|---|---|
| R1 | 大於 0 且不超過 500 萬 | 否 | `STP`，自動直通處理（Straight-Through Processing） |
| R2 | 大於 0 且不超過 500 萬 | 是 | `MANUAL`，人工核保 |
| R3 | 超過 500 萬且未達 2,000 萬 | 是或否 | `MANUAL`，人工核保 |
| R4 | 2,000 萬以上 | 是或否 | `DUAL`，雙軌會審 |

用手指逐列比對兩千萬元，只會命中 R4。若把 R3 改成「不超過兩千萬元」，臨界值就同時命中 R3 與 R4。這帶出決策表一個重要觀念，叫做**命中原則（hit policy）**。

- 採用 Unique，最多只能有一列命中。兩列同時命中表示規則重疊。沒有任何命中是另一個問題，還要獨立測試完整性。
- 採用 First，取第一列符合的規則。調整列次序就可能改變結果，因此順序也要納入版本與測試。
- 如果要列出所有尚缺文件，可以考慮 Collect，把多個符合的輸出收集起來。此時要先說清楚後續流程怎麼解讀這份清單。

DMN 還能表達多個決策的依賴關係，例如先求「累計保額」再決定「核決層級」。即使結果是 `DUAL`，求值本身也不會替兩個部門建立工作。流程要拿到這個結果，經過 BPMN 分流，才會產生待辦。

本書把決策表落實為簡短的 Java 函式 `NewBusinessWorkflow.route`，以便先掌握輸入、輸出和邊界測試。若改用 DMN，必須另行部署決策模型、確認引擎支援的輸入與運算式，再把結果交給主流程。[附錄 C](#appendix-c) 會實際部署這張表，驗證九組輸入與三種異常情境。延伸閱讀可對照 [OMG 的 DMN 規格](https://www.omg.org/spec/DMN/1.6/) 和 [Flowable 的決策表指南](https://www.flowable.com/open-source/docs/dmn/ch06-DMN-Introduction)。

## 1.4 CMMN 從個案目前的資料開始

現在財務人員表示「有疑慮」。一開始只知道申報收入和文件有落差，還不知道要查到哪一步。若把每一種可能性都排列成固定先後順序，光是訪談、補證明、委請專家檢視三項工作，就會產生許多分支。

CMMN 的思考方式是先列出**目前掌握的資料、可採取的工作、必須達成的目標**。下面用同一張要保書做一份個案計畫。

| 構件 | 在財務特案裡的意思 |
|---|---|
| 個案資料 Case File | 收入證明版本、訪談結果、仍有疑義的項目 |
| 階段 Stage | 「釐清財務疑義」把一組相關工作放在一起 |
| 計畫項目 Plan Item | 例如補交證明、安排訪談、專家審查等可能執行的工作 |
| 進入條件 Entry Criterion 與 Sentry | 例如「收到新版證明」這個事件發生，且資料仍有落差，才開放進一步審查 |
| 里程碑 Milestone | 例如「證據已足供核決」。它標示已達成的結果，無須再派一個人去完成這個圖示 |
| 離開條件 Exit Criterion | 例如申請已撤回時，結束不再需要繼續的調查階段 |

試走兩次。第一件在補交證明後已消除落差，可直接達成里程碑。第二件即使拿到證明仍有疑點，於是啟動訪談及專家檢視。兩件採用同一份個案計畫，實際做過的工作卻不同。

Sentry 可以引用其他項目的生命週期事件，也可以使用資料條件。條件滿足後要自動開始，還是讓有權人員手動啟動，是另一個設計選擇。同樣地，哪些項目不可省略、誰可以結束個案、達成里程碑是否足以結案，都必須明定。彈性處理也能有清楚的責任與限制。

只有一條「要求補件後再核保」的迴圈時，BPMN 已能清楚表達。當多項工作可因新證據而開啟、取消或反覆進行，且順序主要由專業人員決定時，才值得評估使用 CMMN。[附錄 D](#appendix-d) 會把這份財務特案計畫交給引擎，讓兩種情境各跑一次。參考 [OMG CMMN 1.1](https://www.omg.org/spec/CMMN/1.1/) 與 [Flowable 的個案模型與條件說明](https://www.flowable.com/open-source/docs/cmmn/ch06-cmmn)。

## 1.5 三種模型怎麼合作？這本書做到哪裡？

假設公司真的需要三種模型，流程可以先取得決策結果，再視需要開啟特案調查。

```text
BPMN 新契約進件
  ├─ 詢問 DMN「該走哪種審查？」← 回傳 DUAL
  ├─ BPMN 建立醫務與財務工作，等待兩邊完成
  ├─ 若財務需要特案調查，開啟 CMMN 個案，保存關聯 ID
  │    └─ 依資料決定是否訪談、補證明或尋求專家意見
  └─ 取得調查結果後，由 BPMN 繼續核保與覆核
```

這是架構示意。真正串接時，要定義「問決策」所用的資料版本，以及「等個案」用哪個 ID 接回結果、多久未回應要處理、主流程撤回時子案如何結束。三種模型各自有清楚契約，才有辦法單獨改版與測試。

**本書把三個引擎分開練習。** 第 1 至 8 章的 BPMN 主流程由 Java 決定分流，財務人員可提交「有疑慮」的意見，再由核保員決定是否要求補件、拒保或送主管覆核。附錄 C 以 DMN 決策表重做相同的分流，附錄 D 以 CMMN 個案模型執行調查。後兩個實驗各有自己的測試資料庫，不會自動從第 8 章的示範啟動。

## 1.6 核保員按下「完成」之後

第 3 章會實作雙軌會審，第 8 章再把這件要保書從頭跑到出單。現在換一件只要人工核保的案子，專心看補件時發生的事。

星期一上午九點，核保員要求補件。星期四上午九點，系統登記了一筆提醒。星期五上午九點，作業人員確認文件齊全。這時，主管問了三個問題。

1. 為什麼星期四有一個結束事件，星期五還能補件？
2. 為什麼星期五又出現「人工核保」？上次的任務沒有存檔嗎？
3. 核保員已經核准，為什麼保單號碼還是空的？

這三題分別牽涉**執行分支、任務識別與交易邊界**。先跟著同一張要保書走一次，再看程式會容易得多。

### 追蹤 T-1 的每個等待點

這次用虛構案件 `T-1`，保額新臺幣一千萬元，需人工審查。下表假設每次操作都已提交，背景執行器由測試控制，所以可以在出單前停下來觀察。

| 時間與動作 | 還在等什麼 | 目前的人工任務 | 已可證明的事 |
|---|---|---|---|
| 週一 09:00 進件 | 核保決定 | `review`，任務 A | 收到進件，有一個流程實例 |
| 同一時刻要求補件 | 收件或到期 | `waitDocs`，任務 B | 任務 A 已完成，第一輪有兩個計時器 |
| 週四 09:00 處理提醒 | 仍等收件或到期 | 仍是任務 B | 提醒已寫入待送資料表，尚無送達證明 |
| 週五 09:00 確認收訖 | 重新核保 | `review`，任務 C | 任務 B 已完成，第一輪的逾時計時器已取消 |
| 複審核准 | 背景出單工作 | 無 | 決定已提交，尚無出單結果 |
| 出單工作成功 | 無 | 無 | 模擬核心回傳保單號碼，流程走到 `issued` |

提醒走的是額外分支，普通結束事件只結束到達它的那條路。複審回到同一個模型節點，引擎會建立另一筆任務。最後兩列都沒有人工待辦，卻只有最後一列具備出單證據。這就是不能用「待辦數等於零」推算案件結果的原因。

本例從進件走到**模擬核心確認出單**為止。核保決定、首期保費處理、出單、契約生效、保單送達都可以是不同的業務事實。本書只實作其中一部分。金額、權限、期限及結案方式都是教學假設，實際商品要另訂規格。

## 1.7 一個流程裡，有哪些不同的識別碼？

讀一段紀錄時，先圈出它能識別的對象。下列 A、B、C 是便於閱讀的代稱，實際值由引擎產生。

| 名稱 | 範例 | 適合回答的問題 |
|---|---|---|
| 流程定義鍵 `processDefinitionKey` | `nbMasterProcess` | 這是哪一種流程？對應 XML 的 `process id` |
| 流程定義 ID | 某次部署產生的 ID | 這個案件實際使用哪一版模型？ |
| 業務鍵 `businessKey` | `T-1` | 這是業務系統的哪一張要保書？ |
| 流程實例 ID | 本次進件的 `pi.getId()` | 這一次受理從哪裡開始，現在在哪裡？ |
| 執行 ID `executionId` | 查詢訂閱後取得的 `waiting.getId()` | 哪一條執行路徑正在等這個訊息？ |
| 任務定義鍵 `taskDefinitionKey` | `review` | 這是模型裡的哪道人工關卡？ |
| 任務 ID `taskId` | 任務 A 或任務 C | 使用者看到、認領、提交的到底是哪一次任務？ |
| 工作 ID `jobId` | 這次待執行的工作 | 要查看哪一筆失敗與剩餘次數？ |

**流程定義**是部署後可執行的模型。**流程實例**是依其中一個定義啟動的一次執行。讀流程圖時，可以用 token（執行標記）表示目前走到的位置。一個案件可以同時有兩個位置，例如醫務與財務各有一份待辦。引擎用 execution 管理位置和作用域，父層也可能有自己的 execution。別把圖上的 token 數直接當成資料表列數。

把上表套到一個常見問題。使用者開了兩個分頁，第一頁已要求補件。補件收訖後，第二頁還停在第一次核保。若後端拿 `T-1 + review` 重新搜尋最新任務，就可能把舊畫面的核准套到任務 C。正確做法是送出任務 A 的 ID，後端同時比對案件、任務、身分及當前狀態。已失效就請使用者重讀案件。

同理，業務鍵讓人容易找回案件，唯一性由應用程式定義。本例限制一張要保書只能啟動一次主流程，在 `nb_case.application_no` 上設主鍵。若允許重送，要先釐清這是同一次請求重送，還是退件後重新申請，再決定是否增加受理批次。

## 1.8 引擎何時停下來？

想像 `startProcessInstanceByKey` 是一個會執行工作的呼叫。一般同步路徑會一直向前，直到遇上需要等待的地方、非同步邊界或流程結束。平行分支也可能在同一個呼叫中依序建立。所謂等七天，是把等待所需的資料存進資料庫，釋放執行緒。

```text
交易一   寫入案件 → 啟動流程 → 經過分流 → 建立人工任務 → 提交
等待期   沒有任何 HTTP 連線需要為此保持開啟
交易二   認領 → 寫入決定 → 完成任務 → 建立出單工作 → 提交
交易三   執行工作 → 取得模擬保單號碼 → 寫入結果 → 結案 → 提交
```

如果交易二的最後一步失敗，且業務表與引擎共用同一筆 Spring 交易，原任務仍在，決定與新工作一起消失。若交易三失敗，交易二已提交，不能期望核保員的舊任務自動回來。更麻煩的是，交易三回滾時，遠端核心可能已經出單。第 5 章會真的讓回覆遺失一次，再觀察兩端的差異。[第 9 章](#chapter9)在引擎操作後讓 SQL 失敗，[第 10 章](#chapter10)再把保單服務搬到另一個 JVM。讀完這兩章，可以自行驗證同一筆交易的界線。

流程引擎的價值，在於跨請求、跨人員的等待、分支及復原有共同的執行語意。單純檢查金額是否大於零，用 Java 就很清楚。若把每個欄位檢核都畫成閘道，流程圖反而不易看出誰需要做決定。

## 1.9 從問題選擇查詢入口

| 想知道什麼 | 首選服務 | 查詢時再帶上什麼 |
|---|---|---|
| 目標版本有沒有部署？ | `RepositoryService` | 定義鍵、版本或指定 ID |
| 案件還在跑嗎？哪條路徑等訊息？ | `RuntimeService` | 實例 ID，必要時加訊息名稱 |
| 哪張任務可由我處理？ | `TaskService` | 任務 ID、實例、候選群組或負責人 |
| 曾走過哪些節點？ | `HistoryService` | 實例 ID、活動 ID、完成狀態 |
| 為什麼還沒執行？ | `ManagementService` | 分查計時、可執行、暫停與死信工作 |

理解資料表能幫助診斷。`ACT_RE_*` 保存部署與定義等資料，`ACT_RU_*` 主要保存執行狀態，`ACT_HI_*` 依歷史設定記錄歷程，`ACT_GE_*` 包含共用資源。在本書的 `audit` 設定下，**尚未結案就查得到歷史實例**。結案後一般不再有該實例的活動執行資料，歷史何時清理則是另一項設定。不要用 SQL 直接改引擎表來模擬完成任務。

### 自我檢查

同一案先出現 `reminderEnd`，後來又出現 `issued`，是不是出單兩次？先看兩筆的活動 ID，再查出單操作鍵和核心回傳的保單號碼。第一筆只結束提醒分支。若同一案件出現不同保單號碼，或本地紀錄與核心結果不符，就要查明是否重複出單、合法拆單或漏記回覆。

## 1.10 同一個人，為什麼前一站能簽、下一站不能簽？

核保員 Ben 也是主管。他核准了一件雙軌案件，畫面上的待辦立即消失。當天另一件同樣保額的案件，Ben 卻看得到「主管覆核」。這是系統漏派工作嗎？

把兩件要保書的核保紀錄攤開來看。前一件是 Ben 自己核保的，另一件的核保員是 Gina。公司規定任何一輪曾經參與核保的人都不能覆核同一案。Ben 登入兩次，職稱都一樣。真正改變答案的，是**他是否曾以核保員身分處理這件申請**。

在實際登入模式，瀏覽器與流程服務之間有一層專為工作台設計的後端，稱為 **BFF（Backend for Frontend）**。這一層由同一套 Spring Boot 程式提供。它向 Keycloak 取得及更新人員權杖，將權杖保留在後端。Vue 透過瀏覽器自動附帶的 Session Cookie 操作。注意這裡談的是登入憑證，和流程圖上用來說明案件走到哪裡的 token 是兩個概念。

| 讀者要問的問題 | 誰負責回答 | 在本書中怎麼找證據 |
|---|---|---|
| 現在操作的人是誰？ | Keycloak 驗證使用者，BFF 驗證伺服器端的登入資料與權杖 | 對照權杖的發行者與主體識別碼 |
| 他平常能辦哪些業務？ | Keycloak 提供角色，後端只接受本系統認得的角色 | Ben 有 `uw` 和 `chief`，分別代表核保和主管覆核 |
| 他能辦這一件嗎？ | 工作台後端比對分區、核決額度與歷次決定 | 在 `nb_scope` 找分區和原保額，在 `nb_decision` 查是否曾核保 |
| 流程真的走到這一步了嗎？ | Flowable 保存目前任務、候選群組與執行狀態 | 這一張待辦還有效嗎？目前是核保還是覆核？ |

第一個問題屬於**身分驗證（Authentication）**，接著判斷允許哪些操作是**授權（Authorization）**。使用者是具體的人，群組描述組織歸屬，角色代表可執行的工作。不同公司可能用群組授予角色。本例刻意把北區、南區放在 Keycloak 群組，將核保、覆核放在應用程式角色。BPMN 所說的候選群組則用工作代碼，三者要靠後端明確對照。

![圖 1-1　兩種身分來源共用同一套業務授權與引擎](figures/e01-profiles.svg)

### 第一遍讀這本書，不用先架登入站

先照第 2 章跑小型引擎測試，再選 `demo` 模式。你可以在同一個工作台切換教學帳號，觀察誰看得到哪些待辦。熟悉流程後，按[附錄 E](#appendix-e)設定 `keycloak`，再走第 8 章同一份劇本。比較兩次操作。第一次，後端依請求標頭中的帳號查模擬名單。第二次，後端會驗證 Ben 的登入狀態與權杖。

兩種模式只切換身分取得與驗證方式。測試和命令列也能直接從 Java 呼叫引擎，這些呼叫用來觀察引擎行為，不能拿來證明網路上的使用者已獲授權。

---

<a id="chapter2"></a>

# 第 2 章　用 Flowable 8 跑完第一張要保書

這一章先讓引擎部署一個只有人工核保的流程。你會用一張要保書啟動流程，完成核保任務，再分別查詢執行狀態與歷史紀錄，確認這次流程已經結束。

## 2.1 用兩道檢查確認載入 Flowable 8

請從書稿根目錄進入 [nb-workflow-demo](code-examples/nb-workflow-demo/) 目錄。專案已附 Gradle Wrapper，第一次執行需要連線取得發行檔與相依套件。專案指定 **JDK 25**。macOS 上若有多個版本，可以先執行 `export JAVA_HOME="$(/usr/libexec/java_home -v 25)"`。Windows 請用 `gradlew.bat`。

```bash
cd code-examples/nb-workflow-demo
./gradlew --version
./gradlew -q dependencyInsight --dependency org.flowable:flowable-engine --configuration runtimeClasspath
./gradlew test --tests '*VersionTest' --tests '*QuickStartTest'
```

第一個 Gradle 指令確認建置工具和 JVM。第二個列出 Gradle 實際解析的相依套件。先找出 `org.flowable:flowable-engine:8.0.0`，再看是由什麼引入。第三個會執行 [VersionTest](code-examples/nb-workflow-demo/src/test/java/com/example/insurance/nb/VersionTest.java)，在測試 JVM 檢查 Java 主版本、載入的引擎類別所屬套件的版本，以及 Spring Boot 的版本。

```java
assertEquals(25, Runtime.version().feature());
assertEquals("8.0.0", ProcessEngine.class.getPackage().getImplementationVersion());
assertEquals("4.1.3", SpringBootVersion.getVersion());
```

這兩道檢查各有用途。`dependencyInsight` 能找出版本衝突與 Gradle 的選版結果，`VersionTest` 則確認測試 JVM 實際載入的 JAR。若日後刻意升版，應同時檢查變更說明、更新版本測試、重跑整套案例。別把斷言放寬成「只要版本有值」。

| 元件 | 本書固定或實際解析的值 | 為什麼這樣選 |
|---|---|---|
| Flowable | `8.0.0` | 主程式使用 `flowable-spring-boot-starter-process` |
| Spring Boot | `4.1.3` | 使用 4.1.x 的固定修補版，以 Spring Boot 的版本清單（BOM）管理共用相依套件 |
| Gradle | `9.3.1` | Wrapper 固定建置工具，Kotlin DSL 寫建置檔 |
| JDK | `25` | 建置、編譯與測試都使用 JDK 25 |
| JUnit Jupiter | `6.0.3` | 測試仍使用 `org.junit.jupiter.api.Test` |
| H2 | `2.4.240` | 行程內的暫存資料庫，無須先架資料庫伺服器 |

Spring Boot 4.1.3 的最低需求是 Java 17，Gradle 支援範圍包括 8.14 以上的 8.x 和 9.x。這是 [Spring Boot 的需求](https://docs.spring.io/spring-boot/4.1/system-requirements.html)。還要再對照 [Gradle 與 Java 相容表](https://docs.gradle.org/current/userguide/compatibility.html)，以 Java 25 執行 Gradle 需要 9.1.0 以上。因此請使用專案附的 9.3.1 Wrapper，並把 IDE 的 Gradle JVM、專案 SDK 和測試 JVM 都設為 25。

Flowable 8 升到 Spring Framework 7、Spring Boot 4 與 Jackson 3，並保留以 Jackson 2 處理 JSON 變數的選項。看到部分 `com.fasterxml.jackson` 套件時，先辨認是 annotations、databind 還是相容模組。本專案解析的 `tools.jackson.core:jackson-databind` 是 `3.1.8`。版本依據見 [Flowable 8.0.0 發行說明](https://github.com/flowable/flowable-engine/releases/tag/flowable-8.0.0)。

## 2.2 從哪裡開始讀專案？

先開 [build.gradle.kts](code-examples/nb-workflow-demo/build.gradle.kts)，再開 [NbWorkflowApplication.java](code-examples/nb-workflow-demo/src/main/java/com/example/insurance/nb/NbWorkflowApplication.java)。主程式啟動 Spring Boot。使用 `walkthrough` 設定檔時，示範跑完就會關閉應用程式。以下節錄建置檔中的相依套件設定。

```kotlin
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
```

本章先透過 Spring 注入的 Java 服務操作流程，在 IDE 的測試中設定中斷點，觀察每筆交易。工作台使用 Web MVC，BFF 用 OAuth 2.0 Client 處理人員登入，Resource Server 驗證文件平台的服務權杖。只有選定 `demo` 或 `keycloak` 才會開啟業務 API。

[application.yml](code-examples/nb-workflow-demo/src/main/resources/application.yml) 指向 H2 記憶體資料庫。Spring 讀取 [schema.sql](code-examples/nb-workflow-demo/src/main/resources/schema.sql) 建立業務表，Flowable 依 `database-schema-update` 管理自己的表。這兩套表共用資料來源。重新建立測試環境時資料會消失，不能拿來練習跨重啟復原。

啟動時會搜尋 `classpath*:/processes/` 下符合設定的 `.bpmn20.xml` 與 `.bpmn` 資源。應用程式的三個流程一起部署，測試時另載入附錄 B 的四個對照模型，所以即使只執行本章的直線流程測試，另一份 XML 驗證失敗也可能讓整個 Spring Context 啟動失敗。遇到這種情況，先找出報錯的資源檔、行號與節點 ID。若在解析階段就失敗，可能還沒有流程定義 ID。[Spring Boot 整合指南](https://www.flowable.com/open-source/docs/bpmn/ch05a-Spring-Boot) 說明了自動組態的運作方式。

## 2.3 第一張圖只有一個等待點

[完整 XML](code-examples/nb-workflow-demo/src/main/resources/processes/simple-nb-underwriting.bpmn20.xml) 的核心如下。這裡略去外層 `definitions`、命名空間和部分名稱，請以連結檔案部署。

```xml
<process id="simpleNbUnderwriting" isExecutable="true">
    <startEvent id="startEvent"/>
    <sequenceFlow id="flow1" sourceRef="startEvent" targetRef="uwReviewTask"/>
    <userTask id="uwReviewTask" name="人工核保審核" flowable:assignee="uw_alice"/>
    <sequenceFlow id="flow2" sourceRef="uwReviewTask" targetRef="endEvent"/>
    <endEvent id="endEvent" name="核保完成"/>
</process>
```

從 `startEvent` 沿著 `sourceRef`、`targetRef` 讀到 `uwReviewTask`，就遇到本圖唯一的等待點。`assignee` 指定一個使用者識別碼，不會替該人建立登入帳號。`isExecutable="true"` 建議明寫。Flowable 8.0.0 的模型類別預設可執行，省略此屬性與明寫 `false` 有差別。這份檔案另附 BPMN DI，提供模型編輯器所需的圖形座標與連線轉折。主流程與收件實驗只提供執行語意。

注意這張圖沒有核准或拒保的判斷。即使傳入 `review="REJECTED"`，也會走到同一個終點。**變數只是資料，圖上必須有讀取它的路由規則，結果才會不同。**

## 2.4 在三個中斷點讀取證據

打開 [QuickStartTest.java](code-examples/nb-workflow-demo/src/test/java/com/example/insurance/nb/QuickStartTest.java)。以下節錄使用了測試類別中由 Spring 注入的服務。

```java
var definition = repository.createProcessDefinitionQuery()
        .processDefinitionKey("simpleNbUnderwriting").latestVersion().singleResult();
assertNotNull(definition);
var pi = runtime.startProcessInstanceById(definition.getId(), "LAB-001");
String id = pi.getId();
Task task = tasks.createTaskQuery().processInstanceId(id)
        .taskDefinitionKey("uwReviewTask").taskAssignee("uw_alice").singleResult();
assertNotNull(task);
```

**第一站，把中斷點設在啟動之前。** 先看定義的 `getKey()`、`getId()`、`getVersion()`。給定鍵之後還加 `latestVersion()`，以免日後有多版卻要求 `singleResult()`。查詢零筆時回傳 `null`，多筆時會拋錯。此處先查定義再按 ID 啟動，可以確保啟動的正是剛才看見的版本。

**第二站，停在完成任務之前。** 看看 `task.getId()`、`task.getTaskDefinitionKey()` 和 `task.getProcessInstanceId()`。即使 Alice 同時有一百件待辦，這次查詢仍只問這件的這一關。再查歷史，`unfinished().count()` 此時為 1。

```java
tasks.setVariableLocal(task.getId(), "draft", "TEMP");
assertNull(runtime.getVariable(id, "draft"));
tasks.complete(task.getId(), "uw_alice", Map.of("review", "DONE"));
```

**第三站，停在完成之後。** 觀察 `RuntimeService` 依 ID 已查無進行中的實例。再查 `HistoryService`，本案有結束時間、終點為 `endEvent`，而 `review` 的歷史值為 `DONE`。任務草稿 `draft` 綁在該任務上，不能期望從流程根作用域取到。這也不代表草稿一定沒有留下歷史。

若外面再包一層 `@Transactional`，在同一筆交易內讀到資料，只證明這個交易看得見。第 6 章會刻意要求回滾，驗證外部查詢能看到什麼。

## 2.5 從資料庫診斷時，避免背誦列數

在連到**同一個測試 JVM 的資料來源**時，可用下列唯讀查詢輔助理解。`?` 是 JDBC 參數，填入 `pi.getId()`。另一個程式自行建立同名 H2 記憶體庫，通常看不到測試資料。

```sql
select ID_, ACT_ID_, PARENT_ID_ from ACT_RU_EXECUTION where PROC_INST_ID_ = ?;
select ID_, TASK_DEF_KEY_, ASSIGNEE_ from ACT_RU_TASK where PROC_INST_ID_ = ?;
select ACT_ID_, START_TIME_, END_TIME_ from ACT_HI_ACTINST
where PROC_INST_ID_ = ? order by START_TIME_, ID_;
```

在等待點先觀察一筆作用中的任務。完成後再看，這筆任務已不在執行期，歷史活動則可看到結束時間。父子 execution 的數量會隨模型改變，不適合作為業務契約。同一個時間戳的多筆活動就算依 ID 排序，也無法證明真實因果順序。

### 小實驗

把測試中的 `review` 改為 `REJECTED`，只改輸入，先預測哪個斷言會失敗。答案是歷史變數應為 `DONE` 的斷言。若你預測終點也會改變，請再沿著 XML 的兩條連線走一次。下一章才加入會改變目的地的閘道。

## 2.6 這一次，換一個沒有進件權的人來按開始

第 2.4 節讓測試直接啟動最小模型。把功能交給其他人之前，先寫下允許公開的動作。本書只開放「受理一件新契約」。[DeskApi](code-examples/nb-workflow-demo/src/main/java/com/example/insurance/nb/security/DeskApi.java) 接受編號、保額與告知旗標三欄，固定交給 `nbMasterProcess`。呼叫端無法填入別的流程鍵，也不能指定自己是主管。

在專案根目錄開第一個終端機。這個練習用 HTTP 就能跑，不用先建置 Vue 或安裝 Keycloak。

```bash
./gradlew bootRun --args='--spring.profiles.active=demo'
```

第二個終端機執行下列命令。兩次用同一個要保書編號，故意讓沒有權限的核保員先送。

```bash
base=http://127.0.0.1:8181
curl -sS "$base/mode"
for user in ben amy; do
  curl -sS -w '\nHTTP %{http_code}\n' "$base/api/cases" \
    -H "X-Demo-User: $user" -H 'Content-Type: application/json' \
    -d '{"no":"NB-201","amount":8000000,"disclosureFlag":true}'
done
curl -sS -H 'X-Demo-User: ben' "$base/api/tasks"
```

1. `/mode` 顯示 `demo`。Ben 送件收到 `403`，沒有建立流程，也未占用要保書編號。
2. 受理人員 Amy 送件收到 `201` 和 `{"id":"…"}`。做第 6 章稽核練習時，請保留流程實例 ID 並讓後端繼續執行。重啟後須重新送件，改用新 ID。
3. Ben 能看到 `NB-201` 的 `review` 待辦，因為八百萬元的案件須人工核保。核保與送件各有權限。
4. Amy 重送相同編號會收到 `409`，表示案件已存在。重做練習請換編號或重啟本機後端。

若已建置 Vue 工作台，Amy 可在「我的送件」看到這件申請，Ben 和 Gina 等符合資格的北區核保員則能認領待辦。查案請用自己取得的流程實例 ID。

![圖 2-1　Amy 看得到自己送的 NB-201，待辦數仍然是零](figures/e04-desk.png)

`X-Demo-User` 只供本機模擬，連得上就能選帳號。先停止後端，依[附錄 E](#appendix-e) 啟動 Keycloak 和工作台，再執行 `curl -i -H 'X-Demo-User: amy' http://127.0.0.1:8181/api/me`，應收到 `401`。請改用 Amy 的帳號登入工作台送件。瀏覽器帶上 Session Cookie，Vue 加入 `X-CSRF-TOKEN`，BFF 用伺服器保存的權杖檢查 `submit` 權限。

Flowable 提供 `candidateStarterUsers` 和 `candidateStarterGroups` 描述候選啟動者，可用來篩選適合呈現的流程。本書用固定業務端點在呼叫引擎前執行授權，不讓使用者直接操作 `RuntimeService`。參考 [Flowable 流程啟動權限與任務指派](https://www.flowable.com/open-source/docs/bpmn/ch07b-BPMN-Constructs)。

---

<a id="chapter3"></a>

# 第 3 章　分流、雙軌會審與核決權限

保額兩千萬元的案件，財務人員先交出「有疑慮」，醫務人員稍後交出「無疑慮」。系統應該採用最後收到的意見嗎？如果兩人把結果寫進同一個流程變數 `approved`，後交的意見就可能覆蓋先前的意見。這一章要把三件事分開處理。

- 哪些人需要提出意見，由進件分流決定。
- 何時可以把意見交給核保員，由並行匯合決定。
- 哪個人有權作最後決定，由核決規則與身分檢查共同決定。

對照 [主流程 XML](code-examples/nb-workflow-demo/src/main/resources/processes/nb-master-process.bpmn20.xml)、[業務服務](code-examples/nb-workflow-demo/src/main/java/com/example/insurance/nb/NewBusinessWorkflow.java) 與 [RoutingTest](code-examples/nb-workflow-demo/src/test/java/com/example/insurance/nb/RoutingTest.java) 閱讀。

## 3.1 先釐清分流規則的邊界

本例只有單一商品與幣別。保額是新臺幣整數元，`disclosureFlag` 表示告知內容是否需要人工檢視。空值代表資料尚未備齊。分流函式先排除無效值，再把完整輸入切成互不重疊的區間。

| 保額與前提 | 旗標 | 結果 | 後續 |
|---|---|---|---|
| 保額 ≤ 0，或旗標缺漏 | 任意或未知 | 拒絕這次輸入 | 不建立案件，不能把檢核失敗記成拒保 |
| 0 < 保額 ≤ 5,000,000 | 否 | `STP` | 直接排入模擬出單工作 |
| 0 < 保額 ≤ 5,000,000 | 是 | `MANUAL` | 人工核保 |
| 5,000,000 < 保額 < 20,000,000 | 已知 | `MANUAL` | 人工核保 |
| 保額 ≥ 20,000,000 | 已知 | `DUAL` | 醫務與財務會審，人工核准後仍須主管覆核 |

```java
static String route(long amount, Boolean disclosureFlag) {
    if (amount <= 0 || disclosureFlag == null) throw new IllegalArgumentException("incomplete");
    if (amount >= 20_000_000L) return "DUAL";
    if (amount <= 5_000_000L && !disclosureFlag) return "STP";
    return "MANUAL";
}
```

用包裝型別 `Boolean` 保留「未知」的可能。呼叫端若先把缺值轉為 `false`，後面再好的決策表也找不回這個差異。若上游傳來的是萬元或不同幣別，必須在進入這個函式前完成單位與適用匯率的確認。請先測 4,999,999、5,000,000、5,000,001，再測 19,999,999、20,000,000、20,000,001。等號放錯位置，正常案例很難察覺。

`submit` 在啟動流程前先求出 `route`，把規則版本 `TRAINING-1` 與分流結果寫入 `nb_case`。這筆寫入和啟動流程共用一筆交易。流程引擎不必取得健康告知全文。這個簡化有代價，單靠範例資料表無法還原原始輸入。實務若要重現當時決策，須另保留經核准的輸入快照或不可變版本參照、商品版次、適用日及規則發行識別。

### 什麼時候值得改用 DMN？

若決策開始按商品、投保年齡、累計保額與通路交叉分級，先整理輸入型別與命中原則。假設兩列分別寫「保額 ≥ 2,000 萬」和「有告知異常」。兩者可同時成立。要求唯一命中時，必須拆成互斥組合。若刻意採優先順序，則要把「同時命中時誰優先」列為驗收案例。

移轉時可保留同一批邊界資料，同時執行舊函式和新表，逐筆比對兩者的路由。若新表另有原因碼，也要驗證該欄位並留下表版本。新表未命中時要能隔離案件。不要讓空結果成為直通的捷徑。[附錄 C](#appendix-c) 會在測試環境啟動 DMN 引擎，以九組輸入比對本章的 Java 路由，並刻意製造兩列同時命中的情境。

## 3.2 決定哪些資料跟著流程走

| 資料 | 所在位置 | 生命週期或使用方式 |
|---|---|---|
| 要保文件、告知明細、聯絡資料 | 真實業務系統，本例不收集 | 依業務權限調閱，流程只需參照 |
| 進件編號、路由、規則版、保單號碼 | `nb_case` | 可與流程及核心結果交叉核對 |
| `route`、`round`、`uwDecision`、`chiefResult` | 流程變數 | 供閘道與照會迴圈讀取 |
| `medicalOpinion`、`financialOpinion` | 兩個不同的流程變數 | 在匯合後仍能同時讀到 |
| `remindAt`、`dueAt` | 該輪的絕對時間 | 每次發照會都重新計算 |
| 工作台的進件人、分區、保額與時間 | `nb_scope` | 與啟動流程同一筆交易，提交時以原保額判斷核決額度 |
| 每次人工決定與操作者 | `nb_decision` | 按任務 ID 留一筆，複審不覆蓋前次紀錄 |

流程、execution 與任務都有作用域。`setVariableLocal` 只改目前作用域。一般的 `setVariable` 會沿可見作用域尋找既有同名變數，所以不能只靠方法名稱猜它一定寫入根節點。若需要根作用域，明確使用流程實例 ID 操作，並避免分支使用相同名稱遮蔽。暫存變數也不適合跨人工等待或非同步邊界傳遞。

照會迴圈還有另一個陷阱。第一次 `review` 寫入 `NEED_DOCS`，第二次仍可能讀到它。收件時範例將 `uwDecision` 重設為 `PENDING`，每次完成核保都要提交新的合法決定。歷史上的第一次要求補件，則由 `nb_decision` 保存。把目前狀態和過去發生的事分開，才能同時支援路由和查核。

## 3.3 一次只選一條路，或一次打開兩條路

```text
routing（排他）
├─ STP     → issue
├─ MANUAL  → review
├─ DUAL    → fork ┬→ medical   ─┐
│                 └→ financial ─┴→ join → review
└─ 其他值   → hold
```

**排他閘道（XOR）** 依 XML 中的連線順序檢查可選條件，先成立者先走。設計上最好讓條件互斥。預設連線只在其他連線均未選中時使用，不要在上面寫條件。若所有條件都為假又沒有預設線，同步命令可能拋例外而回滾。若運算式本身因變數不存在而報錯，預設線也不保證能接住。

以下是人工核保後的兩條出口，省略其他正常分支。注意 `default` 指的是**連線 ID**，`targetRef` 才是目的節點。

```xml
<exclusiveGateway id="decision" name="核保決定" default="unknownDecision"/>
<sequenceFlow id="approved" sourceRef="decision" targetRef="issue">
  <conditionExpression xsi:type="tFormalExpression"><![CDATA[${uwDecision == 'APPROVED' && route == 'MANUAL'}]]></conditionExpression>
</sequenceFlow>
<sequenceFlow id="unknownDecision" sourceRef="decision" targetRef="hold"/>
```

若使用者輸入 `APRROVED`，應用程式的允許清單先拒絕它，任務留在原處。另一個測試直接呼叫引擎，以舊版代碼 `LEGACY` 繞過服務，這時模型會走到 `hold`，沒有出單工作。兩種結果不同，分別驗證兩道檢查。`hold` 留給異常處置，本書未提供解除隔離的業務操作。

**並行閘道（AND）** 分叉時走全部出口。這裡兩份意見都必須提交，一般人工件直接進 `review`。若把一般件也接到 `join`，匯入線會增加，但同一件不可能同時走一般路徑和雙軌路徑，於是誰都等不到足夠的執行分支。

Flowable 8.0.0 在這個閘道比較已抵達的 execution 數與匯入線數。若迴圈可能讓同一條路多次進入，別把計數當成每個部門都已各簽一次的證明。讓分叉與匯合包住一輪完整會審，並在業務表保留部門與輪次。詳見 [並行閘道實作](https://github.com/flowable/flowable-engine/blob/flowable-8.0.0/modules/flowable-engine/src/main/java/org/flowable/engine/impl/bpmn/behavior/ParallelGatewayActivityBehavior.java) 及 [閘道與預設連線規則](https://www.flowable.com/open-source/docs/bpmn/ch07b-BPMN-Constructs)。

### 如果只在有需要時才送醫務或財務呢？

若兩個部門都可能因個別條件而加入，排他閘道只挑一條，並行閘道又會全開。這時可考慮包容閘道。

![三種閘道在同一組核保需求下的比較](figures/b05-gateway-comparison.svg)

可以跑 [GatewayTest](code-examples/nb-workflow-demo/src/test/java/com/example/insurance/nb/GatewayTest.java) 驗證每個旗標組合。請留意包容分流若只選財務，對應的包容匯合不會等醫務。若錯接成並行匯合，財務雖已完成，流程卻可能一直等下去。見 [附錄 B 第 B.5 節](#appendix-b)。

## 3.4 看得到、拿得到與有權核決

`flowable:assignee` 直接指派，`candidateUsers` 列出候選人，`candidateGroups` 列出候選群組。`claim` 讓人員成為負責人，遇到已由他人認領的任務會衝突。從 [Flowable 8 的 ClaimTaskCmd](https://github.com/flowable/flowable-engine/blob/flowable-8.0.0/modules/flowable-engine/src/main/java/org/flowable/engine/impl/cmd/ClaimTaskCmd.java) 可以看到，這個操作無法替應用程式判斷核決限額或職務分離。

`NewBusinessWorkflow.decide` 在同一筆交易中認領並完成任務。以下依照程式的執行順序說明。

1. 用流程實例 ID、任務 ID 和 `active()` 重查。若任務已消失或已被認領，拒絕過期畫面。
2. 從查得的 `taskDefinitionKey` 決定群組，核對操作者的群組與任務的候選群組。醫務的決定不能套到財務任務。
3. 如果是主管覆核，查這個流程實例**所有先前的核保決定**。即使同一人同時擁有 `uw` 與 `chief`，只要曾以核保員身分處理本案就不能覆核。
4. 按節點檢查允許的決定。醫務與財務可填 `CLEAR` 或 `CONCERN`。這兩項意見供核保員參考，不會直接導致拒保。
5. 認領、檢查時間、寫入紀錄，再呼叫 `tasks.complete(taskId, actor.id(), vars)`。若有衝突，整筆交易回滾後再按案件現況回覆。

底層測試自行建立 `Actor`。工作台透過 [CurrentUserProvider](code-examples/nb-workflow-demo/src/main/java/com/example/insurance/nb/security/CurrentUserProvider.java) 取得操作者，實際登入模式由 BFF 從目前 Session 取得權杖，驗證後才把 `nb-api` 角色交給業務服務。兩種工作台模式都會先由 `CaseDesk` 檢查分區與核決額度，再呼叫 `NewBusinessWorkflow.decide`。底層測試若直接呼叫後者，就不會經過工作台這兩項檢查。正式系統還需考量授權生效期間、商品與代理關係。若人員需要先認領再花半天查資料，請拆成「認領」與「提交」兩個交易，提交時再檢查負責人與最新權限。退回公用佇列也要有授權與原因，避免任意 `unclaim`。

## 3.5 讀一次雙軌案例的斷言

```bash
./gradlew test --tests 'com.example.insurance.nb.RoutingTest'
```

這裡指定完整類別名稱，只執行 `RoutingTest`。若用 `*RoutingTest`，也會選到附錄 C 的 `DmnRoutingTest`。

`parallelJoinAndCountersign` 使用一件保額剛好兩千萬元的申請。財務先交「有疑慮」後，核保待辦數仍是零。醫務後交「無疑慮」，兩個意見都還在，核保員這時才可提出核准。此時檢查主管待辦，原核保員自行覆核失敗，換另一位主管核准才建立出單工作。

**練習**　把醫務與財務的提交順序對調。第一次提交之後，斷言應仍是零份核保待辦。再把兩邊的變數名改成同一個，預測哪個斷言會先失敗。兩次都是單執行緒測試，能證明先後順序的效果，無法取代兩名使用者同時提交的併發測試。

## 3.6 同樣叫做「核准」，這一站有最終核決權嗎？

開啟[工作台的業務服務 CaseDesk](code-examples/nb-workflow-demo/src/main/java/com/example/insurance/nb/security/CaseDesk.java)。前面的分流表先決定工作順序。工作台又多問了一題，核保員在這個節點可以直接讓案件進入出單嗎？

本書在兩個 HTTP 模式都採用一條教學規定。一般人工件若要承保，核保員可自行核准的上限是一千萬元。保額為 10,000,001 至 19,999,999 元時，核保員若建議承保，就得改送主管覆核。這條規則只限制核准，不限制要求補件或拒保。**這個限額與兩千萬元的雙軌門檻各有用途。**

| 已進人工核保的案件 | 節點 | Ben 想建議承保時如何做 | 後續 |
|---|---|---|---|
| 10,000,000 元 | `review` | 可以選「核准」 | 直接排入出單 |
| 10,000,001 元 | `review` | 選「送主管覆核」，直接送 `APPROVED` 會得 `403` | `ESCALATE` 送主管 |
| 20,000,000 元 | 醫務、財務皆已完成，回到 `review` | 可以選「核准」，此處表示核保意見同意 | `DUAL` 的核准線一定進主管站 |

為何第三列反而可以按「核准」？回到第 3.3 節，看這個按鈕的決定代碼最後連到哪裡。若日後把雙軌核准線改成直接出單，就必須連同額度檢查一起修改。以「核保員能否讓高額件免覆核出單」寫驗收題，比只驗證按鈕名稱更可靠。

### 看得到一張待辦，不代表已經取得它

在工作台以 Amy 各送一件一千萬元、一千萬零一元的案件。切成北區核保員 Ben，對照兩列按鈕。再換成南區核保員 Dan，兩筆都不應出現在他的清單。即使 Dan 拿到別人轉寄的任務 ID，送出決定時仍會被擋下。

`inbox()` 先用流程定義、未認領狀態與候選群組縮小範圍，逐件核對分區，再由 `choicesFor` 及 `overLimit` 算出能選的決定。送出時後端重新檢查。讀取清單不會認領任務，`claim` 和 `complete` 仍在同一次交易。

在兩個 Profile 各跑同一組案例。下列第一個測試會直接呼叫 API 測試跨區寫入，第二個測試在金額邊界檢查是否誤建出單工作。

```bash
./gradlew test --tests '*ApiTest.branchAndRolesApplyToReadAndWrite' \
  --tests '*ApiTest.delegatedLimitIsInclusiveAndReviewerCannotCountersign'
```

[附錄 E](#appendix-e) 會解釋這些測試如何換掉身分來源，也會讓 Ben 嘗試以主管身分覆核自己剛核保的案件。

---

<a id="chapter4"></a>

# 第 4 章　照會補件的兩個時鐘

一張照會單約定週一上午九點到期。九點零一分，作業人員仍看得到「補件收訖確認」。這能證明還可以補件嗎？

不能。**業務期限**決定何時還能受理，**引擎排程**決定何時實際處理到期工作。即使採用同一個時間來源，兩者仍可能相差幾秒、幾分鐘，甚至跨過一次停機。本章要寫出可以分辨兩者的測試。

## 4.1 把「七天內」翻譯成明確規格

本例從核保員提交 `NEED_DOCS`、服務取到引擎時間 `t0` 時起算。每一輪都重新計時，不沿用上一輪的期限。時間採固定經過時數，以下均以臺北時間顯示。

| 事件 | 計算 | 案例時間 |
|---|---|---|
| 第一輪開始 | `t0` | 2026 年 1 月 5 日週一 09:00 |
| 可開始處理一次提醒 | `t0 + 72h` | 1 月 8 日週四 09:00 |
| 正常收件範例 | `t0 + 96h` | 1 月 9 日週五 09:00 |
| 不再接受這輪補件 | `t0 + 168h` | 1 月 12 日週一 09:00，含該瞬間 |

本例用作業人員執行收訖命令時的伺服器時間判斷，條件為 `now < dueAt`。例如文件平台在 08:59 收到資料，作業人員在 09:01 才確認，本例會拒絕這次操作。如果業務承認的是平台收件時間，就應保存可信的收件證明，逾時先進待查，核對已收未處理清單後再結案。不能直接採信瀏覽器傳入的時間。

另一種需求是「七個工作日，到期日下午五點」。這要先訂出起算日是否計入、時區、行事曆版號、假日順延與臨時停班處理。先用業務行事曆算出截止時刻，保存計算依據，再交給引擎。固定 168 小時解決不了這個問題。

## 4.2 在同一份任務上掛兩個邊界事件

[主流程](code-examples/nb-workflow-demo/src/main/resources/processes/nb-master-process.bpmn20.xml) 中，`waitDocs` 是內勤人員確認補件的人工任務。保戶不必有引擎帳號。第 7 章再示範由文件平台傳入訊息的作法。

```xml
<userTask id="waitDocs" name="補件收訖確認" flowable:candidateGroups="ops"/>
<boundaryEvent id="day3" attachedToRef="waitDocs" cancelActivity="false">
  <timerEventDefinition><timeDate>${remindAt}</timeDate></timerEventDefinition>
</boundaryEvent>
<boundaryEvent id="day7" attachedToRef="waitDocs" cancelActivity="true">
  <timerEventDefinition><timeDate>${dueAt}</timeDate></timerEventDefinition>
</boundaryEvent>
```

| 路徑 | 等待任務 | 其他工作 |
|---|---|---|
| `day3` 非中斷 | 保留同一筆任務 | 建立提醒分支，寫入 outbox，走到普通結束事件 |
| `day7` 中斷 | 取消該輪任務 | 主線走到 `expired`，結果為照會逾期 |
| `waitDocs` 正常完成 | 完成該輪任務 | 撤掉仍附著在任務上的計時器，建立新一筆 `review` |

`timeDuration` 以期間表達，例如 `PT72H`。`timeDate` 指定時刻。`timeCycle` 用於週期性排程。這裡用 `timeDate` 分別指定提醒時間 `remindAt` 和截止時間 `dueAt`。收件與提醒程式也會讀取 `dueAt`，以同一個截止時間判斷能否繼續。[NewBusinessWorkflow.reviewVars](code-examples/nb-workflow-demo/src/main/java/com/example/insurance/nb/NewBusinessWorkflow.java) 在進入等待前就建立兩個 `Date` 變數。

```java
return Map.of("uwDecision", choice, "round", round,
        "remindAt", Date.from(now.plus(Duration.ofHours(72))),
        "dueAt", Date.from(now.plus(Duration.ofHours(168))));
```

到達等待點時，計時器已取得自己的到期時間。若要展延已發出的照會，勿假設單改 `dueAt` 就會重排現有工作。一個容易驗證的做法是明確結束舊輪、建立新輪，保存展延原因，核對舊計時器消失及新期限正確。是否允許重啟時限須由業務決定。

要看計時器在圖上的位置與虛實線差異，可先讀 [附錄 B](#appendix-b)。事件定義見 [Flowable 計時器與邊界事件指南](https://www.flowable.com/open-source/docs/bpmn/ch07b-BPMN-Constructs)。

## 4.3 為何到期後仍看到任務？

在等待交易提交後，計時工作通常位於 `ACT_RU_TIMER_JOB`。背景執行器週期性取得到期工作，轉成可執行 job，再交由工作執行緒處理。工作池忙碌、資料庫延遲或執行器停機都可能使執行時間延後。排程有取件及鎖定機制，無法保證剛好在期限的那一毫秒結束流程。詳見 [Async Executor 的取件與執行方式](https://www.flowable.com/open-source/docs/bpmn/ch18-Advanced)。

範例在 `decide` 內認領任務後，再讀取本輪截止時間。

```java
Date due = (Date) runtime.getVariable(id, "dueAt");
if (!now.isBefore(due.toInstant())) throw new IllegalStateException("too late");
```

這個例外往外傳，由 Spring 回滾認領。它沒有替排程器完成逾期處理，所以短時間仍可能看見一筆無人認領的任務。正式工作台可將這段時間標為「已到期，待系統結案」。隨書工作台沒有這個狀態欄位，逾期提交會收到 `409`。若計時器已先完成，則任務本身已不存在，服務應回報狀態已變更。

### 兩筆交易同時抵達時

| 情境 | 需要觀察的證據 | 處置 |
|---|---|---|
| 截止前已成功提交補件 | 新 `review` 存在，該輪計時器已撤銷 | 顯示複審中 |
| 截止已到，背景尚未處理 | 仍有 `waitDocs`，但時間檢查未通過 | 拒絕一般收件，視業務提供爭議查核 |
| 計時器已先提交 | 歷史終點 `expired`，舊任務不存在 | 不得拿舊請求去完成新任務 |
| 兩個交易都曾看到同一份任務 | 其中一方可能遇到樂觀鎖、資料已不存在或交易回滾 | 離開失敗交易後重讀結果，必要時進例外處置 |

取樣時間與提交時間仍有間隔。本書測到的是可控制的先後順序，沒有證明所有資料庫隔離層級下誰先提交。若規格要求「只要平台先收到，無論何時處理都有效」，收件證明和暫緩逾期就必須進入設計。

## 4.4 提醒分支結束，真的發出通知了嗎？

[ReminderDelegate](code-examples/nb-workflow-demo/src/main/java/com/example/insurance/nb/ReminderDelegate.java) 先比對引擎時間與 `dueAt`。只要已到或超過截止時間，就直接返回。只有尚未到期時，才在處理提醒的同一筆交易中寫入 `nb_outbox`。以 `T-1` 第一輪照會為例，事件鍵為 `T-1:REMIND:1`，最後一段代表輪次。第二輪是另一個事件。若只用要保書編號去重，第二輪合法提醒會被誤擋。

本例在寫入待送事件後就停止。若要接簡訊服務，派送程式還要做下列工作。

1. 取得可派送事件的短期處理權，避免多個工作者同時取走。
2. 再次確認期限、輪次與案件是否仍在等文件。已補件就註記略過。已提交的 outbox 不會因之後取消計時器而自動消失。
3. 以穩定事件鍵提交給供應商，保存受理編號。網路逾時先查受理結果。
4. 分開記錄已登記、供應商已受理與實際送達。若無送達回條，只能證明已送交供應商。

這個做法稱為交易式 outbox。它讓流程狀態和待送事件一起提交。唯一鍵能攔下重複資料列，衝突仍要處理，且供應商端可能已收到前次要求。端到端去重仍需雙方合作。

## 4.5 不等七天，如何驗證時間？

[WorkflowLab](code-examples/nb-workflow-demo/src/test/java/com/example/insurance/nb/WorkflowLab.java) 關閉背景取件，固定引擎時鐘，並在 `@AfterEach` 重設。所有共享時鐘的測試停用平行執行。快轉只改變引擎看到的現在時間，不會自動執行工作。測試還要挑出已到期的那一筆。

```java
Date now = engine.getClock().getCurrentTime();
Job timer = jobs.createTimerJobQuery().processInstanceId(id).list().stream()
        .filter(j -> !j.getDuedate().after(now))
        .min(java.util.Comparator.comparing(Job::getDuedate)).orElseThrow();
Job ready = jobs.moveTimerToExecutableJob(timer.getId());
jobs.executeJob(ready.getId());
```

這個輔助方法只用在本例期限各不相同、同一實例沒有其他混合計時工作的情境。它刻意包含剛好相等的時間，並使用轉換後回傳的工作 ID。若一天內同時有多個不同用途的工作，要再辨識工作類型與節點。強制移動工作屬測試或受控維運操作，不能拿它替代正式排程。

```bash
./gradlew test --tests '*TimerTest'
```

[五個測試](code-examples/nb-workflow-demo/src/test/java/com/example/insurance/nb/TimerTest.java) 分別回答以下問題。

| 方法 | 最有價值的斷言 |
|---|---|
| `remindThenDayFour` | 72 小時後任務 ID 不變，96 小時才收件，之後沒有原輪計時器 |
| `earlyReceiptCancelsBothTimers` | 24 小時就收到資料，兩個計時器都消失，沒有提醒 |
| `exactDeadlineRollsBackClaimEvenBeforeTimerRuns` | 168 小時當下認領回滾，執行到期工作後終點是 `expired` |
| `twoRoundsAndStaleReceipt` | 96 小時開第二輪，168 小時是第二輪提醒，264 小時才到期，舊任務 ID 已失效 |
| `suppressObsoleteReminderWhenBothTimersAreOverdue` | 停機到 192 小時，先執行過時提醒也不新增通知 |

**再想一步**　若故障恢復後先跑第七天的工作，等待任務被取消，還附著在該任務上的提醒計時器也會被移除。若提醒已被取走甚至已送出，取消任務就無法收回它。這正是派送前仍須重查狀態的原因。

## 4.6 誰有權把「已上傳」改成「補件收訖」？

Ben 看完文件，打電話請 Amy 幫忙確認收件。Ben 剛處理過核保，Amy 也能從「我的送件」查到這件申請。他們都能完成 `waitDocs` 嗎？本例把這份責任交給 `ops`，只有 Amy 具備這個角色。文件平台的服務帳號另有 `receive` 權限，最多只能通知文件已到。

在 `demo` 切換帳號，或在 `keycloak` 登出後換人登入。用第 2 章的八百萬元人工件演練下列順序。

| 操作 | 應觀察到的結果 | 為什麼 |
|---|---|---|
| Ben 在核保站要求補件 | Ben 的待辦消失，Amy 多一份「補件收訖確認」 | 新任務的候選群組是 `ops` |
| Ben 直接送 `RECEIVED` 到收件任務 | `403`，兩個計時工作都保留 | 他無權代替內勤收件 |
| Amy 在期限內確認收訖 | 收件任務和兩個計時工作消失，重新出現人工核保 | 人員、任務和時間都通過檢查 |
| Ben 用上一輪核保的任務 ID 提交 | `409`，新一輪任務還在 | 授權成立也不能使用過期畫面 |

第二步和最後一步無法從正常畫面送出。可用[共用 API 測試](code-examples/nb-workflow-demo/src/test/java/com/example/insurance/nb/security/DeskContract.java)重現。該測試使用雙軌件，會審後的補件與複審步驟和上表相同。下列命令也會執行前一節的時鐘測試。

```bash
./gradlew test --tests '*ApiTest.dualReviewWithDocumentsAuditAndOnePolicy' --tests '*TimerTest'
```

這裡還有一個很容易漏掉的時間差。Amy 開著待辦去開會，回來時存取權杖可能已過期。若 Session 和更新權杖仍有效，BFF 可以自行更新。Session 失效就得重新登入。此時若已超過七天，重新登入也不會延長補件期限。登入時效和業務時限分別由 Spring Security 及核保服務判斷。

---

<a id="chapter5"></a>

# 第 5 章　核准以後，怎麼知道只出了一張保單？

案件 `S-3` 已由核保員核准。出單時，核心產生了保單號碼，但回覆在途中遺失。應用程式的 `policy_no` 仍為空。這時重送一次，會取得同一張保單，還是產生第二張？

要答對這題，得先弄清楚哪個系統保存什麼，以及每次重試用哪一個識別碼。這一章會故意讓兩個系統短暫不一致，再把它們核對回來。

## 5.1 先讀完整主流程

以下是 [nb-master-process.bpmn20.xml](code-examples/nb-workflow-demo/src/main/resources/processes/nb-master-process.bpmn20.xml) 的路徑索引。下文重複出現的 `review`、`chief` 與 `issue` 是同一張圖上的共用節點。英文代碼可直接在 XML 搜尋。

```text
進件 routing
├─ STP    → issue
├─ DUAL   → medical 與 financial 都完成 → review
├─ MANUAL → review
└─ 其他   → hold

人工核保 review
├─ NEED_DOCS → waitDocs ─┬─ 收訖 → review（新任務）
│                        ├─ 滿 72 小時 → remind → reminderEnd（旁支）
│                        └─ 滿 168 小時 → expired
├─ REJECTED → declined
├─ ESCALATE 或 DUAL 件核准 → chief
├─ MANUAL 件核准 → issue
└─ 其他 → hold

主管覆核 chief
├─ APPROVED → issue
├─ REJECTED → declined
└─ 其他 → hold

非同步出單 issue
├─ 核心成功 → issued
├─ 明確拒絕 → reconcile → 查證未出單 → notIssued
└─ 技術失敗 → 重試排程，耗盡後進入死信
```

`declined` 是核保決定，`expired` 是照會到期，`notIssued` 是核准後核心明確拒絕且人工確認未出單。`hold`、`reconcile` 和死信都代表待處理情況。主流程未把它們合成一個「失敗」狀態，因為後續負責人、可採取的動作與能對外說明的內容都不同。

**規格邊界**　雙軌意見是供核保與主管參考的資訊。補件後只重回人工核保，不自動重啟會審。若新文件改變醫務判斷，應為意見增加資料版本，讓失效的會審重新執行。本例也未實作加費、除外、客戶接受變更、收費與送達，不能拿 `issued` 推論已扣款或契約已生效。

## 5.2 同步與非同步的差別，落在回滾範圍

假設 `review` 核准之後立刻呼叫同步出單程式。若出單程式拋出未處理的執行期例外，並讓例外傳出 Spring 交易方法，剛完成的任務、簽核紀錄、流程變數都有可能一起回滾。使用者再看到待辦，可能誤以為上一次從未要求出單。

本例把出單設成非同步。以下是主流程實際使用的服務任務。

```xml
<serviceTask id="issue" name="模擬核心出單" flowable:async="true"
             flowable:delegateExpression="${issueDelegate}">
  <extensionElements>
    <flowable:failedJobRetryTimeCycle>R3/PT1M</flowable:failedJobRetryTimeCycle>
  </extensionElements>
</serviceTask>
```

| 時點 | 核保決定 | 出單工作 | 本地保單號碼 |
|---|---|---|---|
| 交易 A 尚未提交 | 仍可能回滾 | 若回滾，工作也不會保留 | 空 |
| 交易 A 已提交，尚未取件 | 已保存 | 可執行 | 空 |
| 交易 B 核心已成功，回覆遺失 | 仍在 | 失敗後等待重試 | 空 |
| 交易 C 同鍵重取結果並提交 | 仍在 | 成功移除 | 與核心相同 |

`flowable:async="true"` 讓引擎先建立工作。提交後，背景執行器才會在另一筆交易中執行服務任務。背景執行緒執行服務任務時仍然會占用資源，仍須設定連線、讀取和整體逾時。若外部處理需要數十分鐘，宜改成送出請求、持久化等待、收到回覆後再前進。第 7 章會示範如何接回覆。參考 [Flowable 的 Spring 交易整合](https://www.flowable.com/open-source/docs/bpmn/ch05-Spring) 與 [工作執行機制](https://www.flowable.com/open-source/docs/bpmn/ch18-Advanced)。

## 5.3 把出單設計成可重送的業務操作

[IssueDelegate](code-examples/nb-workflow-demo/src/main/java/com/example/insurance/nb/IssueDelegate.java) 從 `execution.getProcessInstanceBusinessKey()` 取得要保書編號，組成 `S-3:ISSUE:1`。這個鍵的三段代表案件、操作、操作版次。最後一段固定為 1，因為本例每件只允許一次正式出單。**重試次數不能拿來當操作版次**，否則每一次重試都長得像全新的出單指令。

```java
String policy = core.issue(no + ":ISSUE:1");
int changed = db.update("""
        update nb_case set policy_no=?
        where application_no=? and process_id=? and (policy_no is null or policy_no=?)
        """, policy, no, e.getProcessInstanceId(), policy);
if (changed != 1) throw new IllegalStateException("case mismatch");
e.setVariable("policyNo", policy);
```

這段更新同時核對案件、流程實例與既有保單號碼。如果本地先前記載的是另一個號碼，不能直接覆蓋。此時應中止並調查資料差異。只用 `executionId` 或 `jobId` 作業務去重鍵也不穩妥，重建工作或另開流程之後，技術識別碼可能已改變。

[SimulatedCore](code-examples/nb-workflow-demo/src/main/java/com/example/insurance/nb/SimulatedCore.java) 用 `ConcurrentHashMap.computeIfAbsent` 示範相同鍵回傳同一張模擬保單。它故意不參與 Spring 交易，使本地回滾之後仍可查到遠端結果。它只在單一 JVM 內有效，重啟就遺失。要讓正式核心提供相同保證，可以約定下列契約。

| 收到的指令 | 核心應提供的可驗收行為 |
|---|---|
| 首次收到操作鍵 | 以唯一約束保留該操作，將建單與結果建立在可復原的一致性邊界內 |
| 同鍵、內容相同，已有結果 | 回傳原保單號碼與原受理識別碼 |
| 同鍵、內容不同 | 回覆衝突，保留兩次請求的受控摘要，交由人員判斷 |
| 同鍵仍處理中 | 回覆待處理及查詢方式，避免再開一張單 |
| 查不到結果又無法確認是否受理 | 保留「結果未知」，用有期限的查核與人工升級處理 |

多公司或分次承保時，還要把公司、險種或拆單項次納入業務定義。扣款應有獨立的操作鍵、授權編號與對帳程序。即使出單與扣款都可重送，兩者仍可能只完成其中一項。由哪一方補作、撤銷或退款，需要另建明確的業務流程。

## 5.4 能確定的拒絕與無法確定的結果

**核心已明確回答拒絕。** 本例以 `SimulatedCore.Refused` 表示，委派程式轉成 `new BpmnError("ISSUE_REFUSED")`。XML 在定義層宣告錯誤，並用邊界事件接住。

```xml
<error id="coreRefusal" errorCode="ISSUE_REFUSED"/>
```

```xml
<boundaryEvent id="refused" attachedToRef="issue">
  <errorEventDefinition errorRef="coreRefusal"/>
</boundaryEvent>
<sequenceFlow id="check" sourceRef="refused" targetRef="reconcile"/>
```

`errorRef` 連到 XML 的 `id`，Java 拋出的是 `errorCode`。兩個名字不同是刻意的。預期結果是產生 `reconcile` 待辦，查證未出單後才能以 `CONFIRMED_NO_POLICY` 結案。本例由測試人員模擬查證，真實系統還要附核心回覆證據。

**呼叫逾時或連線中斷。** 這種情況無法證明核心拒絕，保留技術例外，讓工作進入失敗處理。只有下游提供可重送保障才適合自動重試。若無此契約，改成查詢結果或人工對帳，勿把所有例外都包成同一個 `BpmnError`。

## 5.5 實驗室裡真的丟一次回覆

```bash
./gradlew test --tests '*IssueTest' --tests '*ExecutorTest'
```

先讀 [IssueTest.lostReplyUsesSamePolicy](code-examples/nb-workflow-demo/src/test/java/com/example/insurance/nb/IssueTest.java)。`loseReplyOnce` 是故障注入。核心先把號碼保存在記憶體，再丟出 `reply lost after issue`。測試確認本地 `policy_no` 仍空白、原核保任務已完成、核心已有號碼。把引擎時鐘推進一分鐘，執行重試後，本地和核心都要等於**第一次產生的號碼**。

接著看 `deadLetterAndControlledReplay`。使用 Flowable 8.0.0、`R3/PT1M` 設定與一般例外時，工作依下表重試。這是測試控制的到期時間，不代表實際背景輪詢保證準時。

| 第幾次執行失敗 | 下一筆工作 | 剩餘次數 |
|---|---|---|
| 第一次，起點 | 計時工作，到期為第 1 分鐘 | 2 |
| 第二次，第 1 分鐘 | 計時工作，到期為第 2 分鐘 | 1 |
| 第三次，第 2 分鐘 | 死信工作 | 0 |

這裡合計三次嘗試。若工作類型、重試設定或不可復原例外不同，要重新驗證。[Flowable 8 JobRetryCmd](https://github.com/flowable/flowable-engine/blob/flowable-8.0.0/modules/flowable-engine/src/main/java/org/flowable/engine/impl/cmd/JobRetryCmd.java) 可以用來核對計數與去向。

這些測試手動執行工作以控制順序。另有 [ExecutorTest](code-examples/nb-workflow-demo/src/test/java/com/example/insurance/nb/ExecutorTest.java) 使用獨立的 H2 資料庫，真的開啟非同步執行器，只等候歷史出現 `issued`。兩種測試各抓不同的錯誤。前者能逐步重現故障，後者能抓到背景取件根本沒啟動。

## 5.6 監聽器適合負責什麼？

任務監聽器可在建立、指派、完成時準備待辦投影。執行監聽器可在特定節點進出時記錄狀態。監聽器被呼叫時，外層交易可能仍未提交。在監聽器直接寄信，後面若回滾，就會寄出一封指向不存在任務的通知。

本例由 `IssueDelegate` 在取得核心回覆後記錄保單號碼，補件提醒則由 `ReminderDelegate` 寫入 `nb_outbox`。若要改用監聽器，先指定事件、狀態和唯一鍵，例如只有 `issued` 且可查到一致的保單號碼，才把業務投影更新為已出單。不要讓每個普通結束事件都寫入同一個成功狀態，否則第 3 天的提醒分支就可能把案件提前標成已出單。

## 5.7 主管登出之後，誰還能執行出單工作？

假設主管 Cara 送出核准。交易提交後，她便登出並關閉瀏覽器，背景執行器稍後才取得出單工作。若出單服務一定要拿到 Cara 當時的存取權杖，隔天重試時權杖早已過期，出單作業就可能一直失敗。

本例分開留下兩種證據。`nb_decision` 記下誰在什麼任務做了哪個決定。背景執行器從已提交的工作繼續，`IssueDelegate` 用業務鍵呼叫本機的 `SimulatedCore`。工作不保存使用者密碼、BFF Session ID 或權杖。即使主管送出核准後立刻登出，已提交的出單工作仍可繼續。

| 問題 | 本機可以核對的證據 | 若改接遠端核心 |
|---|---|---|
| 誰核准這一案？ | `review`、`chief` 的操作者與決定 | 以業務案件 ID 關聯原始授權紀錄 |
| 誰呼叫出單服務？ | 本機引擎執行委派程式 | 另設只允許出單的機器身分，指定核心 API 為受眾 |
| 重試能否多出一張？ | 同一個 `:ISSUE:1` 與模擬核心核對 | 對方須持久保存冪等鍵及原結果，換權杖不能換業務鍵 |

**實驗**　在第 8 章由 Cara 完成覆核後登出，以 Amy 回到「我的送件」重新整理，直到看到 `LAB-` 開頭的模擬保單號碼。工作可能早在登出前就完成。若要單獨確認「覆核請求先結束，出單工作後執行」，請執行 `./gradlew test --tests '*ApiTest.dualReviewWithDocumentsAuditAndOnePolicy'`。這個測試關閉自動取件，等覆核的 HTTP 要求結束，再從測試執行緒執行工作。測試並未在兩步之間登出。可對照 `ExecutorTest` 的實際背景取件案例。

第 7 章會真正用 Keycloak 核發文件平台的服務權杖。那個帳號只供收件，沒有代表主管核准或呼叫遠端保單核心的權限。

---

<a id="chapter6"></a>

# 第 6 章　改版、稽核與事故查核

週五上線後，客服接到兩通電話。一位客戶想知道，為什麼剛收到的提醒仍寫七天，而新版流程已改成十天。另一位表示已收到保單，工作台卻顯示「出單處理中」。第一通要查版本與實際期限，第二通要查核心回覆與工作狀態。先把兩條查核路徑分開。

## 6.1 在途案件到底固定了哪一版？

同一個流程鍵成功部署新定義，通常會取得新的定義版本。以流程定義鍵啟動時，引擎會選取對應租戶範圍內的最新版本。若部署策略略過重複資源，重啟服務未必產生新版本。若按規格需要特定版本，先選出符合生效條件的定義，再按 ID 啟動。詳見 [Flowable 部署與版本編號](https://www.flowable.com/open-source/docs/bpmn/ch06-Deployment)。

[GovernanceTest.oldInstanceRetainsDefinition](code-examples/nb-workflow-demo/src/test/java/com/example/insurance/nb/GovernanceTest.java) 用一個獨立的流程鍵做實驗。第一版指派給 Alice，第二版改給 Bob，兩份模型的任務鍵都叫 `uwReviewTask`。

| 案件 | 啟動時機與方法 | 預期結果 |
|---|---|---|
| `V-1` | 只部署第一版時，以定義鍵啟動 | 即使部署第二版，原待辦仍是 Alice |
| `V-2` | 第二版部署後，以定義鍵啟動 | 使用第二版，指派 Bob |
| `V-3` | 第二版部署後，指定第一版的定義 ID | 仍能啟動第一版，指派 Alice |

這只證明流程實例綁定定義，以及已建立的任務沒有被改寫。**舊流程仍可能執行今天部署的 Java 程式。** 假設第一版與第二版都引用 `${issueDelegate}`，升級 Spring Bean 後，第一版明天才到達出單節點，也可能呼叫新版 Bean。

因此要分開記錄每件申請使用的流程、規則與程式版本，並保留當時的時限與人員授權資料。

| 層次 | 要保留什麼 | 缺少時會發生什麼 |
|---|---|---|
| 流程 | 實例 ID、定義 ID、部署資源摘要 | 不知道實際走過哪張圖 |
| 商品與核保決策 | 規則版、適用日、決策輸入版本、原因碼 | 無法重現當初為何轉人工 |
| 時限 | 照會輪次、起算、實際截止、行事曆版 | 舊案可能被新設定重新解讀 |
| 服務 | 發行版本、下游介面版本、操作鍵 | 無法說明重試使用了哪一版協定 |
| 人員 | 登入人、代理關係、當時的核決權限 | 用今天的職務去猜昨天是否有權核准 |

回到第一通電話。先查該輪 `dueAt` 與當時的核准規格，再查通知模板取的是實際截止值，還是今天的預設天數。若客戶收到的內容與已排定的工作不同，改流程圖未必能修好已發出的通知。

## 6.2 如何將在途案件遷移到新版流程？

先決定適用日用送件日、正式受理日還是其他基準。假設只影響生效日後的新進件，就沒有理由改動所有等待中的計時器。若舊版存在必須立即修正的問題，才需要比較保留舊版、相容修補及實例遷移的成本。

1. **盤點**每個定義 ID 的在途數量，分出單一待辦、雙軌尚未匯合、已提醒未逾期、已送核心未確認等狀態。
2. **建立對照**，列出舊節點與新節點的映射，包含仍等待的訊息名稱、變數型別、輪次、候選人及剩餘期限。
3. **在隔離環境驗證**，先呼叫遷移驗證 API，再以各狀態的案件演練遷移與後續完成。結構可遷移，不代表期限或授權正確。
4. **小批執行與停損**，逐案核對任務數、工作種類與期限、業務鍵、外部操作鍵、歷史連續性。遇到差異先停止擴大。
5. **復原計畫**需處理已產生的外部效果。重新部署舊 XML 不會自動搬回實例，也無法收回已寄出的通知。

[官方實例遷移指南](https://www.flowable.com/open-source/docs/bpmn/ch08-ProcessInstanceMigration) 提供 `validateMigration` 與節點映射範例。本書的版本實驗保留原實例，沒有執行遷移。

## 6.3 三種「歷史」各自能證明什麼？

把第 4 章的補件案件分別交給客服、稽核與維運。客服問案件有沒有結束，稽核問核保員先後做了哪些決定，維運問工作為何重試。這些問題需要的紀錄不同。

- **引擎歷史**可以用 `HistoryService` 查流程、活動、任務與變數，具體能查到哪些內容，取決於引擎設定和資料是否已清理。
- **業務決策紀錄**保留每次任務的決定與操作者。正式設計還要考慮適用規則、理由、身分證據、存取控制與完整性驗證。
- **外部系統證據**包括供應商受理與回條、核心保單號碼和查詢結果。僅憑歷史活動有結束時間，無法判斷外部操作是否成功。還要查明活動是正常完成、被中斷，或走了錯誤處理路徑。

### Flowable 8 的歷史等級

8.0.0 的 [HistoryLevel 列舉](https://github.com/flowable/flowable-engine/blob/flowable-8.0.0/modules/flowable-engine-common/src/main/java/org/flowable/common/engine/impl/history/HistoryLevel.java) 有六個值。下表列讀取重點，並非每個開關的完整保證。個別定義和引擎設定可能影響實際結果。

| 設定 | 優先檢查的資料 |
|---|---|
| `none` | 關閉一般流程歷史時，現有查詢功能還能否運作 |
| `instance` | 流程實例的開始與結束 |
| `task` | 人工任務歷史，適合先評估最低待辦追蹤需求 |
| `activity` | 活動足跡。不要假定低一級的每一種資料都會累加，也不要假定沒有變數資料 |
| `audit` | 本例使用。查活動、任務及持續更新的歷史變數值 |
| `full` | 增加變數更新等細節，需評估可見內容、容量與寫入成本 |

為什麼 `activity` 要特別小心？8.0.0 的 [DefaultHistoryConfigurationSettings](https://github.com/flowable/flowable-engine/blob/flowable-8.0.0/modules/flowable-engine/src/main/java/org/flowable/engine/impl/history/DefaultHistoryConfigurationSettings.java) 對任務和變數使用不同的判斷條件。任務歷史判斷含 `task` 或至少 `audit`，變數判斷有以 `activity` 為門檻的路徑。若要據此做資料最小化，應以實際查詢和資料表檢查驗收，別只讀等級名稱。也可對照 [歷史查詢指南](https://www.flowable.com/open-source/docs/bpmn/ch10-History)。

### 實作一筆稽核查詢

```sql
select c.application_no, c.rule_version, d.task_id, d.step,
       d.actor, d.decision, d.recorded_at
from nb_case c join nb_decision d on c.process_id = d.process_id
where c.application_no = ?
order by d.recorded_at, d.task_id;
```

在 `auditKeepsCurrentValueButDecisionTableKeepsBothActions` 中執行上面的查詢，代入 `TX-2` 會依序看到 `NEED_DOCS`、`RECEIVED` 和 `REJECTED`。測試本身加上 `step='review'`，只比對兩次核保決定，因此不含內勤收件的 `RECEIVED`。若只查 `uwDecision` 的歷史變數實例，得到的是最後的 `REJECTED`。一個欄位的最終值無法描述處理過程。若必須判斷同毫秒內的嚴格順序，還要設計每案序號或因果參照。

## 6.4 出單失敗的查核順序

第二通電話最不該做的事，是一接到通報就重送。先找出這張要保書對應的流程實例 ID，查核心的 `applicationNo:ISSUE:1`，保留結果與查詢時間，同時查下列工作類型。

```java
var timers = jobs.createTimerJobQuery().processInstanceId(id).list();
var ready = jobs.createJobQuery().processInstanceId(id).list();
var suspended = jobs.createSuspendedJobQuery().processInstanceId(id).list();
var dead = jobs.createDeadLetterJobQuery().processInstanceId(id).list();
```

| 現象 | 再看什麼 | 判斷方向 |
|---|---|---|
| 只有計時工作 | 所屬節點、到期時間、例外摘要、剩餘次數 | 可能是正常照會，也可能是出單失敗後的重試 |
| 可執行工作長時間未處理 | 執行器、鎖定狀態、工作池與資料庫連線 | 區分沒有工作者、工作者忙碌與下游阻塞 |
| 已有死信，核心查得到同鍵保單 | 比對商品、案件與結果是否相符 | 可重取相同結果才考慮受控重送，否則走對帳補登 |
| 核心查不到且結果不明 | 查詢延遲、通路受理紀錄、請求識別碼 | 保留待查狀態，暫緩重送 |
| 無待辦也無工作 | 實例是否仍在、是否等待訊息、歷史終點 | 從實際等待點或結果查起 |

若兩人同時認領一份待辦，可能遇到已被認領、任務不存在、樂觀鎖或業務唯一鍵衝突。失敗交易回滾後再查，如果系統能辨認是同一筆已成功的請求，且內容相同，就可以設計成回傳原結果。本書工作台對已失效的任務 ID 一律回覆 `409`。兩個不同決定不可合併為成功。可重現的輸入錯誤也不該由背景程式無限重試。

## 6.5 上線前帶著證據驗收

| 項目 | 驗收方式 |
|---|---|
| 引擎與業務交易 | `businessAndEngineRollBackTogether` 在完成任務、建立工作後要求回滾。舊任務復原，決定與工作都消失 |
| 資料庫結構 | 正式環境採受控 DDL，設定 `flowable.database-schema-update: "false"`，先在相同資料庫產品與版本演練升級、備份和還原 |
| 停機恢復 | 用持久化資料庫模擬跨過提醒及逾期時間，檢查沒有過期通知，並量測工作消化速度 |
| 查詢與容量 | 量測群組待辦查詢、已到期工作中最長的等待時間、死信數、外部結果未知時長及歷史表成長，依服務目標訂告警 |
| 封存與清理 | 依資料類型訂保留與停止刪除條件，先抽樣還原一件含補件和覆核的完整紀錄，再核准清除範圍 |
| 敏感資料 | 抽查流程變數、歷史、工作錯誤訊息、堆疊與日誌，確認沒有意外留下健康資料或憑證 |

`database-schema-update` 與 BPMN 自動部署是不同開關，前者管資料庫結構，後者管模型資源。關閉自動建表不代表禁止模型上線。設定意義可查 [Flowable 引擎組態](https://www.flowable.com/open-source/docs/bpmn/ch03-Configuration)。

```bash
./gradlew test --tests '*GovernanceTest'
```

上述指令只驗證實例版本、同交易回滾和決策歷史。其餘驗收項目需要目標環境與資料治理規格。尤其是記憶體資料庫，不能提供多節點、故障切換與實際保留政策的測試證據。

## 6.6 有權覆核，就有權調閱所有人的決定嗎？

稽核人員要求查明某張要保書為什麼送到主管手上。核保主管有權完成自己的待辦，是否也有權調閱這件申請的所有簽核紀錄？這是兩項不同的授權。本例讓北區稽核人員 Helen 逐案查閱，沒有給她核准或重送死信的能力。

在同一次啟動的工作台裡，用 Amy 複製「我的送件」列出的流程實例 ID。切換為 Helen，在「查核決策紀錄」貼上它。若使用第 2 章的 `demo` 後端，也可以直接比較回覆。請將第一行換成本次送件取得的 ID。

```bash
id='取代為流程實例ID'
for user in cara helen; do
  curl -sS -w '\nHTTP %{http_code}\n' -H "X-Demo-User: $user" \
    "http://127.0.0.1:8181/api/cases/$id/audit"
done
```

Cara 收到 `403`。Helen 收到 `200`，回覆中的 `submission` 記錄受理者、時間和金額，`decisions` 逐項列出任務、節點、操作者、決定和時間。若案件剛進件，清單為空也合理。用第 8 章的完整案件驗證時，應讀到六筆。

在 `keycloak` 下，紀錄裡的操作者看起來像一串十六進位數字。本例只信任一個發行者，以其 `sub` 的 UUID 移除連字號後作為識別碼。顯示名稱可改，不能用它串接歷史。若要接多個發行者，應保留 `iss` 與 `sub` 的組合或對照到公司內部穩定的人員代碼。若同一人可有多個帳號，職務分離也要依該人員代碼檢查。

**稽核範圍**　本例保存成功送件和已提交的決定。被擋下的要求不會產生核決紀錄。正式環境另需保存拒絕原因代碼、使用者識別、時間、相關案件、請求識別碼和當時適用的權限版本，並保護紀錄的完整性。工作台只提供業務所需的身分資訊。存取日誌也須遮罩回呼網址中的授權碼，不可記錄 Cookie、CSRF 防護值、各類權杖、密碼或保戶告知內容。工作台沒有公開任意查表、改流程變數、搬移節點或重送死信的管理端點。

---

<a id="chapter7"></a>

# 第 7 章　文件比流程早到，怎麼接住回覆？

核保員按下「發出照會」，外部文件平台很快就傳回文件到件通知。此時流程還沒有建立訊息訂閱。回覆程式查不到等待中的執行路徑，就誤把這份通知當成無效資料丟棄。幾天後，保戶明明已交齊文件，卻收到逾期提醒。

這一章將收件改成一個可單獨執行的實驗。先練習**保存訊息、找到正確的一輪照會、只推進一次**，再討論如何併回第 4 章。主流程仍由內勤確認補件，這個實驗有自己的流程鍵 `receiptLab`。

## 7.1 先拆開兩個看似相同的事件

- 文件平台說「有一批資料可供下載」。這是外部事件，適合用中間訊息捕捉事件。
- 作業人員說「資料已核對，這一輪文件齊全」。這是人員判斷，適合用使用者任務。

![文件平台透過訊息流回傳通知，壽險公司再建立人工檢查任務](figures/b03-message.svg)

上方泳池代表外部平台。下方流程先停在 `prepare`，作業人員確認發出照會之後，才進入 `awaitReceipt`。此處沒有人工待辦，只有訊息訂閱。文件一到，才建立 `verify` 讓人員檢查。這個獨立流程驗證接收動作，沒有逾時計時器，也沒有出單權限。

以下節錄自 [receipt-lab.bpmn20.xml](code-examples/nb-workflow-demo/src/main/resources/processes/receipt-lab.bpmn20.xml)。`message` 位於 `definitions` 下，捕捉事件位於 `process` 中。

```xml
<message id="docsReady" name="NB_DOCS_READY_V1"/>
```

```xml
<intermediateCatchEvent id="awaitReceipt" name="等待文件平台通知">
  <messageEventDefinition messageRef="docsReady"/>
</intermediateCatchEvent>
```

XML 用 `messageRef` 指向訊息宣告的 `id`。Java API 使用的是 `name`，也就是 `NB_DOCS_READY_V1`。若把 `docsReady` 當訊息名稱去查，就找不到預期訂閱。參考 [Flowable 的訊息事件和訂閱查詢](https://www.flowable.com/open-source/docs/bpmn/ch07b-BPMN-Constructs)。

## 7.2 回覆到底屬於哪一案、哪一輪？

假設同一張要保書發出兩輪照會。第一次要求檢驗報告，第二次要求財務資料。第一輪平台回覆若延遲，單靠要保書編號就可能誤結束第二輪等待。

| 識別碼 | 範例 | 用途 |
|---|---|---|
| `event_id` | `E2` | 是否已收過同一份通知？用來辨識重送 |
| `request_ref` | `REF-B-1`、`REF-B-2` | 此通知屬於哪一輪照會？ |
| `process_id` | 各輪內部流程 ID | 哪個 Flowable 實例在等這一輪？ |
| `executionId` | 由訂閱查詢當場取得 | 此刻應該喚醒哪一條路徑？ |

本例每輪開一個獨立的收件流程。`lab_request` 保存照會參照、流程 ID 和已接受的事件 ID。`lab_inbox` 保存平台通知，`event_id` 為主鍵。正式平台若只保證來源內唯一，鍵須加入來源系統或租戶。每次外送時就要保存關聯，不能等回覆到了才從目前畫面猜測。

## 7.3 把收到與套用分成兩筆交易

打開 [ReceiptLab.java](code-examples/nb-workflow-demo/src/main/java/com/example/insurance/nb/ReceiptLab.java)。先看 `accept`，再看 `apply`。交易式 inbox 是收件端的持久化記錄，作用與第 4 章的待送 outbox 相互對應。

**交易一，先保存。** `accept` 將通過驗證的通知存成 `NEW`。第 7.6 節的 HTTP 端點會等這筆交易提交，再呼叫 `apply`，最後才回傳處理狀態。即使第二筆交易失敗，第一筆已保存的通知仍在。如果主鍵衝突，先讓原交易回滾，再讀既有資料核對。這個教學事件只有兩欄，所以 `sameEvent` 比對事件 ID 與照會參照。若事件包含文件清單與版本，還要比對規範化後的內容摘要。

**交易二，再套用。** `apply` 對 inbox 列和照會列依固定順序執行 `FOR UPDATE`。先判斷是否已套用、是否已有其他通知完成本輪，再查引擎。

```java
var waiting = runtime.createExecutionQuery().processInstanceId(request.id())
        .messageEventSubscriptionName(MESSAGE).singleResult();
if (waiting == null) return "PENDING";

runtime.messageEventReceived(MESSAGE, waiting.getId(), Map.of("receiptEvent", event));
```

`waiting.getId()` 是具有訊息訂閱的 execution ID。不要將任務 ID 或流程實例 ID 隨手代入。這裡的模型每個實例只允許一個同名等待，因此可以 `singleResult()`。若改成平行等待多份文件，必須增加精確的關聯方式，查到多筆時也不能取第一筆。

成功喚醒後，程式在同一筆本地交易更新 `received_event` 並把事件改為 `APPLIED`。任一步失敗都要一起回滾。這項保證依賴共用的資料來源和交易管理，不能直接套用到遠端 REST 引擎。

| 方法回傳值 | inbox 實際狀態 | 含義 |
|---|---|---|
| `PENDING` | 仍為 `NEW` | 尚未建立關聯或尚無訂閱，保留給稍後處理 |
| `APPLIED` | `APPLIED` | 本事件已套用，再執行得到同一結果 |
| `STALE` | `STALE` | 同一輪已採用另一筆通知，保留晚到紀錄 |

`PENDING` 是方法回傳值。要找仍待處理的資料，請查 `lab_inbox.state='NEW'`。本例由測試或同一事件的重送再次觸發 `apply`，沒有自動輪詢。若要接真實平台，應增加下次嘗試時間、最大等待時間、最後錯誤、未配對告警與人工重送紀錄。找不到訂閱也可能代表撤件或識別碼錯誤，無限重查只會掩蓋問題。

## 7.4 把三種時間順序逐步跑過

```bash
./gradlew test --tests '*ReceiptTest'
```

[ReceiptTest](code-examples/nb-workflow-demo/src/test/java/com/example/insurance/nb/ReceiptTest.java) 故意讓順序不理想。以下第一個案例最適合在 IDE 裡單步執行。

| 操作 | 觀察結果 |
|---|---|
| `accept("E1", "REF-A")`，接著套用 | 尚無照會對照，回傳 `PENDING` |
| `open("REF-A")`，再次套用 | 有對照但還停在 `prepare`，仍是 `PENDING` |
| 完成 `prepare` | 人工待辦為零，此刻正等訊息 |
| 再次套用 `E1` | 回傳 `APPLIED`，建立一份 `verify` |
| 重跑同一事件 | 還是原本的 `verify`，任務 ID 不變 |

第二個案例先把 `REF-B-1` 做完，再建立 `REF-B-2`。新事件 `E3` 指向舊輪次時得到 `STALE`，第二輪訂閱仍在。第三個案例用相同 `E5` 送出不同照會參照，證明主鍵衝突只表示編號已存在，不能直接視為內容相同。

## 7.5 若要併回主流程，期限應掛在哪裡？

把「等待平台」與「內勤確認」畫成兩步後，會出現一個新問題。假設週一 08:59 已收到資料，09:00 到期，內勤到 09:10 才完成檢查。此案到底算不算逾期？

| 核准的時限規格 | 對應模型 |
|---|---|
| 截止前有可信收件證明即可 | 收到有效事件就結束對客戶的等待，另開內勤處理時限 |
| 截止前必須確認資料完整 | 將等待與檢查包成子流程，對整個子流程計時，另定準時收件但尚待人工查核的例外 |
| 同一輪允許分批上傳 | 逐份記錄收件，依必要文件清單判斷齊備，未齊時保留原期限，另訂補正規則 |

若使用中間訊息捕捉事件，不能直接把活動邊界計時器貼在事件圓圈上。可改用包住等待的子流程、可附著邊界事件的接收活動，或用事件型閘道等待互斥結果。選擇前先判斷提醒是否應保留原等待，詳見 [附錄 B](#appendix-b)。

本實驗每輪只接受一筆「整批資料已到」通知。若平台逐份上傳，第二份合法文件會被這個簡化模型視為過期事件。改造時應先把去重單位改為文件與版次，再決定何時送出整批齊備的流程訊息。此時連收件 API 的資料格式和去重規則都要調整。

## 7.6 文件平台沒有員工帳號，該怎麼登入？

先分清楚「誰送來通知」與「通知對應哪一輪」。在 `keycloak` 模式下，文件平台以 OAuth 2.0 的 **Client Credentials** 授權流程取得存取權杖，收件端驗證權杖及 `receive` 權限。要判斷通知屬於哪一輪，仍須核對 `event_id`、`request_ref` 和 Flowable 訊息訂閱。拿到有效權杖，不能讓舊的照會變成這一輪。

[文件平台模擬程式](code-examples/nb-workflow-demo/scripts/receipt.mjs)在 Node.js 後端執行。從專案根目錄另開終端機，在第 2 章的 `demo` 或[附錄 E](#appendix-e)的 `keycloak` 已啟動時執行同一個命令。

```bash
node scripts/receipt.mjs
```

`demo` 從固定名單取得 `docs-service`。`keycloak` 則用機密用戶端身分到權杖端點驗證，提出 `grant_type=client_credentials`，再以服務自己的 Bearer 權杖呼叫 `POST /api/receipts`。這是文件平台的伺服器對伺服器呼叫。平台使用自己的機密，既不經過 Vue，也不借用 BFF 保存的 Amy 登入資料。若有人從工作台登入後直接對收件端點送出要求，即使帶著有效的 Session 和 CSRF 防護值，仍會得到 `403`。讀者可對照 [Keycloak 服務帳號說明](https://www.keycloak.org/docs/latest/server_admin/index.html) 與 [OAuth 2.0 第 4.4 節](https://www.rfc-editor.org/rfc/rfc6749.html#section-4.4)。

```text
keycloak receipts 202 PENDING
keycloak receipts 202 PENDING
keycloak receipts 409
keycloak cases 403
```

四列各有用意。第一列模擬通知先到，API 已保存但還沒有對應的流程。第二列用完全相同的事件重試，不增加資料列。第三列保留事件 ID 卻換了照會參照，應報衝突。最後讓文件平台嘗試啟動新契約，應被拒絕。換成 `demo`，只有第一欄的模式名稱不同。

**再往下追一步**　腳本只送通知，沒有呼叫 `open` 建立 `REF-7` 的收件流程。此時連 `prepare` 都還不存在，所以 API 回傳 `PENDING`。執行下列測試，先透過 HTTP 儲存通知，再用 Java 建立收件流程、完成 `prepare`，重送後得到 `APPLIED`。第三次送出時查到原本的 `verify`，證明只建立過一張待辦。

```bash
./gradlew test --tests '*ApiTest.receiptReplayedAfterSubscriptionWakesOnce'
```

正式系統應把來源系統納入去重與照會對照，並檢查它是否有權回報這一批文件。這裡只有一個文件平台，沒有實作輪詢重送、外部文件下載或收件人員的完整工作台。

---

<a id="chapter8"></a>

# 第 8 章　親手追蹤一件新契約

現在輪到你接手一件新契約。保額剛好兩千萬元。醫務審查沒有疑慮，財務審查則希望核保員進一步確認。核保員發出照會，內勤確認文件收齊後，核保員決定核准。接著該做什麼？

先別查 XML。拿張紙寫下三個數字。此時有幾份人工待辦、幾個照會計時器、幾筆可執行的出單工作？再列出「主管核准已提交、出單工作尚未執行」時的三個數字。這兩個時間點是本章的驗收題。

## 8.1 不開 IDE 也能看見每一步

在 [範例專案](code-examples/nb-workflow-demo/) 根目錄執行下列命令。這是獨立的本機示範，使用 H2 記憶體資料庫和模擬保單核心。執行完就關閉，不會對外送件或發送提醒。

```bash
./gradlew -q bootRun --args='--spring.profiles.active=walkthrough'
```

下面是 [Walkthrough.java](code-examples/nb-workflow-demo/src/main/java/com/example/insurance/nb/Walkthrough.java) 的執行結果。待辦依節點鍵排序，方便前後比較。第一行的順序不代表財務必須先於醫務。

```text
進件 | 待辦=[financial, medical] | 計時=0 | 可執行=0
medical CLEAR | 待辦=[financial] | 計時=0 | 可執行=0
financial CONCERN | 待辦=[review] | 計時=0 | 可執行=0
review NEED_DOCS | 待辦=[waitDocs] | 計時=2 | 可執行=0
waitDocs RECEIVED | 待辦=[review] | 計時=0 | 可執行=0
review APPROVED | 待辦=[chief] | 計時=0 | 可執行=0
chief APPROVED | 待辦=[] | 計時=0 | 可執行=1
出單回覆 | 待辦=[] | 計時=0 | 可執行=0
NB-800 | 終點=issued | 模擬保單=LAB-1
```

答案是 **1、0、0** 和 **0、0、1**。第一次核准之後，雙軌件還缺主管覆核。第二次核准之後，流程要等出單工作成功。若你預測第一次核准就有出單工作，請回第 3 章看 `route == 'DUAL'` 的出口。若預測第二次核准時流程已結束，請回第 5 章讀非同步邊界。

這次命令列示範的資料都在同一個 JVM 內產生。照會後立即模擬收訖，所以兩個計時器一起取消。第 4 章才是快轉至第 3 天、第 4 天與第 7 天的實驗。第 7 章的 `receiptLab` 是替代收件方案，在這次示範中沒有啟動。

## 8.2 把每一行對回兩份證據

| 示範觀察 | 引擎端應看到 | 業務端應看到 |
|---|---|---|
| 財務意見送出 | `review` 出現，兩個意見變數各自存在 | 醫務、財務各有一筆決定 |
| 要求補件 | `waitDocs` 與兩個邊界計時器 | 第一筆 `review` 記為 `NEED_DOCS` |
| 確認收訖 | 同一個 `review` 節點出現新任務 | `waitDocs` 記為 `RECEIVED` |
| 複審核准 | 主管待辦一份 | 第二筆 `review` 記為 `APPROVED` |
| 主管核准 | `issue` 工作一筆 | `chief` 的操作者與人工核保員不同 |
| 出單成功 | 流程終點 `issued` | `nb_case.policy_no` 與模擬核心一致 |

[WalkthroughTest](code-examples/nb-workflow-demo/src/test/java/com/example/insurance/nb/WalkthroughTest.java) 從歷史回查兩次 `review`、一次 `issue` 與終點，再查六筆人工決定。數一遍這六筆，就是醫務、財務、首次核保、補件收訖、複審、主管。注意只有五種任務定義，卻有六筆決定。這也是第 1 章為何要求用任務 ID 保存核決紀錄。

若想觀察真實交易順序，把中斷點設在 `Walkthrough.show`，第一次進入時記下 `id`。`show` 只列出任務定義鍵。要看任務 ID，請在 `Walkthrough.complete` 呼叫 `workflow.decide` 前暫停，記下兩次 `review` 的 `next.getId()` 和 `next.getProcessInstanceId()`。前者更換，後者保持相同。

## 8.3 將自然語言需求改寫成驗收案例

以下三題是在範例之外的設計練習，先寫出預期結果，再決定要改模型、程式還是資料結構。

### 練習一　補件可能改變原來的財務意見

**給定**　醫務與財務會審都已完成，財務意見依據第 1 版文件。

**當**　作業人員確認第 2 版財務資料已收到。

**則**　保留仍適用的醫務意見，將原財務意見標為待更新。更新前不得建立主管覆核任務或出單工作。

設計時先保存意見所依據的文件版號。僅補做財務審查時，不要把單一路徑直接接回原本的雙軌匯合，否則又要等一次醫務意見。可以新增一條單獨的財務複審路徑，完成後回到核保，並檢查有效意見的版號。

### 練習二　主管退回原核保員補充說明

**給定**　案件正在等主管覆核。

**當**　主管選擇退回，要求原核保員補充說明。

**則**　結束主管待辦、保存退回原因，並為原核保員建立新待辦。若他已調職，就改派有權處理的群組。此時出單工作應為零筆。

需要同步修改主管可用決定、路由條件、負責人解析、決策紀錄與測試。原樣照搬 `REJECTED` 會把案件結掉。用 `NEED_DOCS` 又可能錯發保戶照會。先分清誰被要求補充，才能決定要不要開啟客戶期限。

### 練習三　逾期後平台才補送準時收件證明

**給定**　平台的可信時間戳記顯示文件在截止前已收到，但通知因連線中斷而延遲。

**當**　補送通知抵達時，原流程已在 `expired` 結案。

**則**　保留原結案時間與平台收件時間，另開爭議查核。不得將通知套用到下一輪或覆寫歷史。

如果這類情況常見，應回到第 4 章調整「到期」的語意，例如先進入待核對清單，等平台回覆或人工確認後才做最終決定。這會多一個等待點，也要為這個等待點安排負責人和處理期限。

## 8.4 結案前的最後一個問題

主管問「這件完成了嗎？」請先說清楚他問的是哪一件事。任務完成要查該次簽核。流程結束要查實際終點。保單是否存在要向核心核對。若要查保費或契約效力，還需要收費或契約系統的紀錄。

能把這些問題分開，才有辦法把流程圖變成可測試、能對帳、出錯後知道如何查核的系統。

## 8.5 換七個帳號跑完同一件要保書

前面用 Java 逐行推進。現在換成不同人透過 HTTP 操作，讓背景執行器自己出單。只需建置一次 Vue 工作台。以下從專案根目錄開始，使用 Node.js 22.21.0 和 JDK 25。

```bash
(cd ui && npm ci && npm run build)
./gradlew bootRun --args='--spring.profiles.active=demo'
```

開啟 `http://127.0.0.1:8181/`，右上角可換帳號。想用真實登入再做一次，停止後端，依[附錄 E](#appendix-e)啟動 Keycloak，改用 `./gradlew bootRun --args='--spring.profiles.active=keycloak'`。網址不變，右上角改成「登出」。換人時先按登出，再到 Keycloak 確認登出，看到登入頁後才交給下一位。只要重啟後端，前一次的 H2 案件就會消失。兩次各建立一件即可。

![圖 8-1　雙軌件的授權判斷，圖中略去中間的補件回合](figures/e03-review.svg)

| 次序 | 帳號 | 在同一張 `NB-800` 上操作 | 驗收重點 |
|---|---|---|---|
| 1 | `ben` | 找「受理新契約」 | 沒有這個表單。下方自動測試另外直接送出進件要求，得到 `403` |
| 2 | `amy` | 金額維持 20,000,000 元，按「啟動流程」 | 我的送件出現 `DUAL`。複製流程實例 ID |
| 3 | `eve` | 醫務意見選「無疑慮」 | 只完成醫務，Ben 還沒有核保待辦 |
| 4 | `finn` | 財務意見選「有疑慮」 | 兩邊意見都到了，才進人工核保 |
| 5 | `dan` | 查看南區核保待辦 | 同樣有核保角色，仍看不到這一件北區案 |
| 6 | `ben` | 按「要求補件」 | 核保站暫時結束，產生收件任務 |
| 7 | `amy` | 以內勤身分按「確認收訖」 | 新一輪核保重新建立 |
| 8 | `ben` | 按「核准」 | 主管覆核已建立，但他自己看不到。不能用第二個角色跳過職務分離 |
| 9 | `cara` | 以另一位主管身分按「核准」 | 覆核完成，出單交給背景工作 |
| 10 | `amy` | 回到「我的送件」，稍後重新整理 | 查到 `LAB-` 開頭的模擬保單號碼 |
| 11 | `helen` | 貼入第 2 步的流程實例 ID，查核決策紀錄 | 六筆決定，核保與覆核的操作者不同 |

如果希望改走「主管拒保」，另用一個新編號從第 2 步重跑。讀到「尚無模擬保單號碼」只表示這個欄位是空的，光看這欄無法區分等待、拒保和技術故障，請回到第 6 章的查核順序。

### 怎麼證明有人繞過畫面也簽不了？

[瀏覽器測試](code-examples/nb-workflow-demo/ui/tests/desk.spec.js)為每個人建立分開的瀏覽器環境。除了逐步看畫面，還以各帳號的身分送出三次越權請求，分別為 Ben 進件、Dan 跨區核保、Ben 自行覆核。最後檢查六筆紀錄與模擬保單。實際登入時每個人各有一個 BFF Session，越權測試也帶合法的 CSRF 防護值，才能確認被拒絕的原因是業務權限。工作台啟動後，另開終端機，從 `nb-workflow-demo` 根目錄執行下列命令。瀏覽器測試會自動產生新編號，可以和手動建立的 `NB-800` 並存。

```bash
cd ui
npx playwright install chromium
npm run test:e2e
```

已安裝 Google Chrome 的 macOS 或 Linux 也可以在 `ui` 下執行 `PW_CHANNEL=chrome npm run test:e2e`，省去下載 Chromium。預期輸出當前模式與 `1 passed`。切換後端 Profile 後需再跑一次，單次通過只驗證當下的模式。

---

<a id="chapter9"></a>

# 第 9 章　Flowable 與 Spring 交易管理實戰

下午四點半，Ben 按下「核准」。系統跳出資料庫錯誤，他重新整理後卻找不到剛才的待辦。客服問「這一件要請 Ben 重簽嗎？」工程師說「我看過紀錄，`complete()` 跑完了」。這句話還不夠回答客服。

**要找出最後一次成功提交的交易。** 在同一筆交易中查得到新狀態，代表目前的工作進度。以本例的讀取已提交資料（Read Committed）為例，其他連線要等這筆交易提交後，才能讀到異動。如果第一筆交易已提交，第二筆才失敗，回滾第二筆也無法把第一筆取消。

本章會故意違反資料庫約束，觀察哪些寫入會被撤銷。請用第 8 章的 `nb-workflow-demo`，不必啟動 Docker、Keycloak 或 Kafka。

## 9.1 一件要保書，跨過幾次交易？

拿一件 810 萬元、須人工核保的案件練習。受理、核保與出單可能分別發生在週五、下週一和週一稍晚。誰也不會為了等核保人員上班，讓星期五那條資料庫連線鎖著資料列過週末。

![圖 9-1　相同的核准動作，外層交易範圍改變後的兩種結果](figures/09-transaction.svg)

| 時間 | 發起者 | 這次提交要讓什麼成立 |
|---|---|---|
| 週五 16:30 | Amy 受理 | `nb_case` 有案件與流程 ID，`nb_scope` 有保額、分區和受理人，Flowable 有核保待辦 |
| 週一 09:10 | Ben 核准 | 原待辦完成，`nb_decision` 多一筆，出單工作可供背景執行器領取 |
| 週一 09:11 | 工作執行緒 | 更新本地保單號碼並完成流程，或留下後續處理依據 |

這裡有兩種會讓引擎暫停的地方。第一種是 User Task 等待外界輸入。第二種是刻意放入的非同步接續點，例如本書的 `flowable:async="true"`。抵達這些位置後，當次引擎呼叫可以返回上層應用程式。外層交易仍可能繼續執行 SQL，最後才決定提交或回滾。

再細分一層，Flowable 建立工作與執行器取得、執行、登記失敗重試，可能牽涉更多短交易。表格按業務觀察點分組，不能拿它推算引擎總共下了幾次 `COMMIT`。

## 9.2 誰決定這筆交易從哪裡開始？

從 [CaseDesk](code-examples/nb-workflow-demo/src/main/java/com/example/insurance/nb/security/CaseDesk.java) 的受理入口往下讀。以下保留主要順序。

```java
@Transactional
public String start(Application input) {
    User user = users.current().human();
    user.require("submit");
    if (input.amount() == null) throw new IllegalArgumentException();
    String id = workflow.submit(input.no(), input.amount(), input.disclosureFlag());
    db.update("insert into nb_scope(process_id,branch,amount,started_by) values(?,?,?,?)",
            id, user.branch(), input.amount(), user.actor().id());
    return id;
}
```

呼叫經過 Spring 代理物件時，交易攔截器先找交易管理員。預設的 `REQUIRED` 會加入目前可參與的交易，找不到才開新的。`workflow.submit` 也有註解。在本例中，兩次呼叫與 Flowable 使用同一個 Spring 交易管理員、同一個受管理的 JDBC 資源，`JdbcTemplate` 也參與其中。`submit` 回傳流程 ID 時，`start` 還有一行 SQL 要執行。

請把呼叫畫成一串，從左往右看。

```text
HTTP → Spring 代理 → CaseDesk.start
    → workflow.submit
        → INSERT nb_case
        → runtime.startProcessInstanceByKey
        → UPDATE nb_case.process_id
    → INSERT nb_scope
    → 返回代理，嘗試提交
```

**同一台資料庫主機**無法保證同一筆交易。兩個 schema 可以透過同一條具備權限的連線更新，兩個指向同一個 schema 的連線池也可能各自提交。先查實際使用的 `DataSource`、交易管理員與呼叫路徑，再看資料表放在哪裡。參考 [Flowable 的 Spring 整合](https://www.flowable.com/open-source/docs/bpmn/ch05-Spring)及 [Spring 交易傳播](https://docs.spring.io/spring-framework/reference/data-access/transaction/declarative/tx-propagation.html)。

## 9.3 實驗一　已經取得流程 ID，最後一行 SQL 卻失敗

從專案根目錄執行。`FailureAfterEngineTest` 使用獨立的 H2 記憶體資料庫 `tx_probe`，其中的 `TX-1`、`TX-2` 與第 6 章同名案件互不相關。測試也關閉背景取件，讓我們有時間觀察工作。

```bash
./gradlew test --tests '*FailureAfterEngineTest' \
  --tests '*GovernanceTest.businessAndEngineRollBackTogether'
```

打開 [FailureAfterEngineTest](code-examples/nb-workflow-demo/src/test/java/com/example/insurance/nb/FailureAfterEngineTest.java)。`scopeInsertFailsAfterStart` 在業務交易開始前，先在測試資料庫加一個刻意設計的限制。

```sql
alter table nb_scope add constraint block_test_amount
check (amount <> 8200000);
```

Amy 送進 `TX-1`，金額 820 萬元。這個金額在核保路由中合法，直到寫入 `nb_scope` 才會違反限制。測試會核對錯誤原因中的限制名稱，免得把驗證失敗或其他錯誤當成想看的情境。課堂上可以在 `db.update` 前暫停，看見區域變數 `id` 已經有值。

回到交易外，分別查詢案件、權限範圍、執行中流程、歷史流程及待辦。五個數字都是零。前兩項驗證業務資料，後三項驗證引擎。只查執行中流程有個盲點，一件已經結束的案件也會查不到執行中流程。

這次使用同步寫入的歷史資料。若公司另設非同步稽核、外部日誌或訊息平台，要逐項確認各自的提交時間。回滾後仍然可能留下 HTTP 請求紀錄，這對查核嘗試過哪些操作很有用。

## 9.4 實驗二　同一個錯誤，為什麼有時待辦回得來？

`TX-2` 和 `TX-3` 都是先受理 810 萬元的人工件，讓受理交易完整提交，取得原始任務 ID。再用同一個輔助方法 `approve` 執行核准。這裡直接呼叫領域服務以控制交易範圍，省略工作台的身分取得。請保留正式入口的授權檢查。

```java
assertThrows(DataIntegrityViolationException.class, () ->
    new TransactionTemplate(tm).executeWithoutResult(tx -> {
        approve(id, tid);
        failAfterApproval(id);
    }));
```

在 `approve` 的最後，測試先證實舊待辦已消失、簽核紀錄有一筆、出單工作也有一筆。接著，`failAfterApproval` 故意將分區欄位 `branch`（圖 9-1 的分公司欄位）設為 `NULL`。這筆額外的 SQL 只用來模擬後續寫入失敗。兩件申請都直接呼叫 `workflow.submit`，只建立 `nb_case` 和流程，省略工作台的 `nb_scope`。因此這次寫入失敗的原因是 `branch` 不允許空值。

`TX-3` 的版本移除外面的 `TransactionTemplate`，原本 `workflow.decide` 上的 `@Transactional` 保留。

```java
approve(id, tid);
assertThrows(DataIntegrityViolationException.class,
        () -> failAfterApproval(id));
```

| 交易外的查核項目 | TX-2 同筆交易回滾 | TX-3 核准已先提交 |
|---|---|---|
| 原核保待辦 | 同一個 ID，尚未認領 | 已完成 |
| 本次核保紀錄 | 0 筆 | 1 筆 |
| 待執行出單工作 | 0 筆 | 1 筆 |
| 原受理結果 | 保留 | 保留 |
| 現在請 Ben 重簽嗎？ | 排除原因後，可重新送出原待辦 | 不可，先查已提交的核准與出單工作 |

測試特別比較任務 ID。若程式在失敗後另建核保任務，待辦筆數同樣是 1，卻已改變流程軌跡。只有比對原 ID 和認領狀態，才能分辨回滾與重新派工。

## 9.5 實驗三　獨立交易會留下什麼？

`requiresNewSurvivesOuterRollback` 用 `TransactionTemplate` 明確設定傳播方式。外層送進 `TX-4`，內層使用 `PROPAGATION_REQUIRES_NEW` 送進另一件 `TX-5`。內層正常結束後，外層呼叫 `setRollbackOnly()`。查詢結果是 `TX-4` 沒有待辦，`TX-5` 有一筆。

為什麼要用兩件案件？若內層要讀取外層尚未提交的案件，可能查不到，也可能因鎖定而一直等待。獨立交易還可能需要額外的資料庫連線。多條執行緒都握著外層連線等內層取用連線時，連線池會成為瓶頸。

| 需求 | 較合適的處理方式 |
|---|---|
| 核保紀錄必須與任務一起完成 | 讓兩者參與同一個 `REQUIRED` 交易 |
| 記下失敗嘗試，即使主交易回滾也要留下 | 評估獨立稽核交易，記錄「嘗試失敗」，避免依賴未提交的外鍵 |
| 遠端核心已建立保單 | 查詢遠端結果，依營運規則決定補登或補償 |
| 一週後才會收到文件 | 提交等待狀態，收件時另開短交易 |

## 9.6 例外怎麼走，會改變結果

Spring 預設遇到未被處理、傳出交易代理的 `RuntimeException` 或 `Error` 會回滾。若程式以受檢例外表示無法完成的業務寫入，應明確設定 `rollbackFor`，也要查公司是否改過全域預設。參考 [Spring 回滾規則](https://docs.spring.io/spring-framework/reference/data-access/transaction/declarative/rolling-back.html)。

```java
@Transactional(rollbackFor = IOException.class)
public void recordDecision(String taskId) throws IOException {
    // 示意。讓 IOException 傳出交易方法，由外層統一翻譯成 HTTP 回應。
}
```

以下三種寫法常讓人誤判。

1. **捕捉例外後回傳失敗字串。** 攔截器看到正常返回，若底層尚未標記回滾，前面的異動可能提交。若內層已標記 rollback-only，外層嘗試提交還可能收到 `UnexpectedRollbackException`。
2. **在同一個物件裡呼叫 `this.saveInNewTransaction()`。** 預設代理模式下，這條路徑沒有再經過代理，新的交易設定可能根本沒生效。移到另一個受管理的 Bean 或使用 `TransactionTemplate`。
3. **把正常業務分支當成技術例外。** 第 5 章的 BPMN 錯誤若被邊界事件接住，引擎可以正常走到對帳待辦並提交。這正是要留下的業務結果。

## 9.7 一個核保決定，兩個不同的重試單位

回到開頭的客服問題。先用案件編號找流程，再用 `taskId` 查該次決定。若原待辦仍未認領且沒有簽核紀錄，確認使用者仍有權限後可以重送。若決定已提交、出單 Job 失敗，要復原的是出單工作。重新請人核准會扭曲作業紀錄。

還有一個棘手的情況。資料庫可能已經提交，但瀏覽器剛好斷線。畫面上的紅字只能告訴你這次沒有拿到正常回覆。先查詢，不要把相同的業務決定再送入另一個流程。

**章末練習**　把 `approvalWithinTransaction` 測試方法加上 Spring 測試用的 `@Transactional`，想想 `assertThrows` 後的查詢還能代表交易外的觀察嗎？答案是不能直接這樣判斷。外層測試交易可能仍然存在，而且已被標記為 rollback-only。這也是隨書測試刻意讓每個交易真正結束，再重新查核的原因。

下一章把出單移到另一個 JVM。請帶著一個問題往下讀。本地交易回滾時，另一個服務已提交的保單會跟著消失嗎？

---

<a id="chapter10"></a>

# 第 10 章　Flowable 在微服務架構中的應用

保單服務已經建立保單，卻把第一次回覆延後了 3.5 秒。流程服務只等了兩秒就判定讀取逾時。這時候，你會讓系統重試嗎？

如果下一次呼叫一定建立新保單，重試有風險。若保單服務認得這是上一次操作，還能交回原來的保單號碼，流程就能用原操作鍵取回結果。本章會把這兩秒拆開來看。

## 10.1 先決定誰有權回答哪個問題

本章採用集中式流程服務，內嵌 Flowable 8。公司的另一種選擇是讓各領域微服務各自內嵌引擎，彼此只交換商業結果。例如核保部門可以內部維護醫務會審流程，只向新契約流程回覆最終核保決定。選擇時，先問哪一組人會改流程、誰值班、誰要查跨部門的整體進度。

![圖 10-1　工作台只接觸流程服務，四個 JVM 各自管理自己的資料](figures/10-rest.svg)

| 服務與連接埠 | 能回答的問題 | 本章的責任界線 |
|---|---|---|
| workflow · 8181 | 誰簽了？現在等什麼？ | BFF 管理登入，流程服務執行 BPMN、保存分流快照和決定 |
| underwriting · 8183 | 這個分流與核決層級相符嗎？ | 依保額和主管結果再檢核一次 |
| application · 8182 | 出單用的受理額度是否已保留？ | 一件一筆，拒絕出單時可以釋回 |
| policy · 8184 | 到底有沒有建立保單？ | 保單號碼與建立結果的查核依據 |

範例中的「受理額度」是教學用的占用紀錄。`HELD` 代表這件要保書已有一筆額度保留紀錄。`reservation.app_no` 的主鍵可防止同一件重複登記。成功後保留占用，明確拒絕才改為 `RELEASED`。沒有實作公司總額度計算、收費或真實保單契約。拆出這一步，是為了讓下一篇的補償有一筆可以查證的業務資料。

## 10.2 在本機啟動四個 JVM，跑完五個測試

停止第 8 章的工作台。從書籍根目錄進入 [REST 專案](code-examples/nb-microservices-rest/)。需要 JDK 25、Python 3.10 以上。Python 只負責啟動服務及發送測試請求，業務程式仍由 Java 執行。使用 macOS 或 Linux 終端機，先確認 `java -version` 也是 25。

```bash
cd code-examples/nb-microservices-rest
./gradlew clean bootJar
python3 lab.py verify
```

這裡建置的是四個 Spring Boot JAR。`verify` 會開四個 JVM，每個 JVM 有自己的 H2 檔案，讀取不同資料夾。測試用一個新建的暫存目錄，開頭會列出位置。看到 `PASS 01` 到 `PASS 05` 後，腳本會停止自己啟動的服務。只跑測試不需要 Node.js、Docker、Keycloak 或 Kafka。

| 測試 | 看什麼 |
|---|---|
| 01 正常出單 | 流程的保單號碼與保單資料庫的筆數 |
| 02 回覆逾時 | 遠端已有一張保單，本地第一次嘗試沒有留下成功紀錄 |
| 03 同鍵重送 | 相同請求取回原結果，換金額得到 `409` |
| 04 明確拒絕 | 額度釋回、保單零張，內勤查核後才能結案 |
| 05 權限 | Ben 不能進件，Amy 不能讀稽核明細 |

若只有 `BUILD SUCCESSFUL`，還沒驗證服務間的行為。整合測試由 [lab.py](code-examples/nb-microservices-rest/lab.py) 執行 [scenarios.py](code-examples/nb-microservices-rest/scenarios.py)。初讀時，先找 `begin`、`mine` 與 `inspect`。三者分別代表進件、工作台看到的保單號碼，以及保單系統自己查到的資料。

## 10.3 從核准走到第一個遠端交易

第 8 章中，Cara 核准後，引擎便建立出單工作。本章保留這個界線，把 `issueDelegate` 替換成 [RestIssue](code-examples/nb-microservices-rest/workflow-service/src/main/java/com/example/insurance/nb/RestIssue.java)。正常出單需要依序呼叫三個服務。

```java
if (!call(e, "CHECK").equals("OK")) throw new BpmnError("ISSUE_REFUSED");
call(e, "RESERVE");
String result = call(e, "ISSUE");
if ("REFUSED".equals(result)) {
    call(e, "RELEASE");
    throw new BpmnError("ISSUE_REFUSED");
}
e.setVariable("policyNo", result);
```

假設保額是 2,000 萬元。`CHECK` 會再次檢查是否走 `DUAL` 且主管已核准。這道檢查依賴流程服務保存的分流與金額。若 `CHECK` 回覆 `DENIED`，流程會直接轉入人工查核，此時尚未保留額度，也沒有呼叫保單服務。Ben 能不能簽、Cara 與 Ben 是否同一人，仍由前面幾章的流程服務驗證。遠端檢核通過後才能保留額度與出單。

每次 `call` 先在流程服務的 `dispatch` 登記命令，送 HTTP 請求，再核對回覆的案件、動作、金額及結果碼。正常路徑上的三次遠端呼叫都由**同一筆背景工作**執行。每個遠端服務收到請求後，開自己的交易。即使四個 JVM 剛好在同一台機器，Spring 的一般本地交易也無法透過 HTTP 接管對方的提交。可參考 [Spring 宣告式交易的適用範圍](https://docs.spring.io/spring-framework/reference/data-access/transaction/declarative.html)。

代價是等候網路時，流程服務還握有交易資源。範例只呼叫三個短作業，連線與讀取分別限制為一秒及兩秒。正式環境要看尾端延遲、連線池、工作執行緒及重試總時間。遇到可能等上幾分鐘的人工或批次作業，應保存等待狀態，再由外部結果喚醒流程。

## 10.4 一個操作識別碼究竟代表什麼？

本書限制一件要保書最多建立一張保單。`NORMAL:ISSUE:1` 表示這件要保書的第一次出單意圖。網路重試十次，尾碼依然是 1。改成 `:2` 就等於宣告另有一次合法的出單意圖，必須另外設計核准條件與資料庫限制。

以下改用測試 01 的 300 萬元自動直通件 `NORMAL`，列出 `ISSUE` 請求的主要欄位。省略主機、訊息長度及本機服務驗證標頭。

```http
POST /commands HTTP/1.1
Idempotency-Key: NORMAL:ISSUE:1
Content-Type: application/json

{
  "id": "NORMAL:ISSUE:1", "no": "NORMAL", "op": "ISSUE",
  "amount": 3000000, "route": "STP",
  "chief": "PENDING", "result": "REQUEST"
}
```

沿著 [Journal.execute](code-examples/nb-microservices-rest/participant/src/main/java/com/example/insurance/nb/Journal.java) 往下看，這是服務端真正提供的保證。

1. 先核對動作應由哪個服務處理，並檢查 ID 與內容是否一致。
2. 查 `result_log`。同一 ID、同一組欄位值，回傳原結果。欄位不同就拒絕，不能把 300 萬的保單當成 800 萬的回覆。
3. 新操作在同一筆交易內執行業務寫入，記下原始命令及回覆。保單資料和查詢依據一起提交。
4. `result_log.op_id` 是主鍵，`policy.app_no` 也是主鍵。兩個請求同時查無舊資料時，仍需由唯一性限制阻止雙寫。

本例同時搶寫時，落敗的一方可能收到 `409`。上層應等失敗交易結束，再以原鍵核對業務結果。案例 03 驗證依序重送，沒有模擬高併發壓力。真實情境還要區分「另一筆仍在執行」與「內容衝突」，才知道應延後查詢或退回修正。

## 10.5 把兩秒鐘拆開看

測試 02 用 `SLOW-2` 送一件 300 萬元的直通件，故意略過人工關卡。保單服務的 [HTTP 入口](code-examples/nb-microservices-rest/participant/src/main/java/com/example/insurance/nb/Inspection.java) 透過 Spring 代理呼叫 `journal.execute`。交易提交後，若動作是 `ISSUE`、案件編號以 `SLOW-` 開頭，且這個服務行程第一次處理該操作 ID，才會停 3.5 秒再回覆。

| 相對時序 | 保單服務 | 流程服務 |
|---|---|---|
| 收到第一次請求 | 建立 `LAB-SLOW-2`，連同回覆一起提交 | 等候回覆 |
| 約兩秒 | 保單仍然存在 | 讀取逾時，這次背景工作的本地交易回滾 |
| 下一次背景工作 | 憑原鍵取回已保存的結果 | 重新呼叫檢核、保留與出單 |
| 全部成功 | 仍然只有一張 | `nb_case.policy_no` 有值，`dispatch` 留下三個結果 |

請注意第二列。`SLOW-2` 是直通件，沒有人工核准紀錄。受理案件與建立出單工作已在先前的交易中提交。這次背景交易回滾後，連本地 `dispatch` 的三筆操作紀錄也一起撤銷。只憑這張表查無紀錄就判定「從未送出」，會做出錯誤的復原決定。

本例以 `R3/PT5S` 設定背景工作重試。重試時會從 `CHECK` 開始，三次呼叫都沿用各自的原操作鍵。試想，若把延遲移進 `Journal.execute` 的交易裡，結果會如何？其他連線在兩秒時可能還讀不到那張保單。等待位置改變了交易提交的時間，也改變了這個測試驗證的故障。

## 10.6 實際用工作台做一次

在 REST 專案根目錄依序建置 Vue、重新打包、啟動工作台。`lab.py` 直接執行 JAR，若沿用未含 `ui/dist` 的舊檔，首頁就不會顯示。`demo` 與 `keycloak` 分開存檔，重做同一模式請換編號。

```bash
(cd ui && npm ci && npm run build)
./gradlew bootJar
python3 lab.py demo
```

看到 `READY` 後開啟 `http://127.0.0.1:8181/`。照第 8 章送一件 `REST-2000`。再送 `SLOW-300`，保額改為 300 萬元，取消勾選人工檢視。Amy 重新整理「我的送件」，Helen 用流程 ID 查核決策紀錄。`dispatch` 陣列按操作 ID 排序，列序不代表執行順序。

第三件 `REFUSE-300` 也填 `3000000` 並取消勾選人工檢視。保單服務明確拒絕後，流程釋回額度，進入 `reconcile`。核對 `REFUSED` 與 `RELEASED` 後，由內勤 Amy 確認未出單。正式作業還需獨立對帳及授權，教學工作台省略外部對帳畫面。

按 Ctrl+C 停止工作台，再依附錄 E 啟用教學 Realm。第一行會建立或啟動容器。若已在 `localhost:8280` 啟動 Keycloak，直接執行第二行。

```bash
./scripts/start-keycloak.sh
python3 lab.py keycloak
```

`workflow-service` 提供 BFF 與流程 API，只支援 `demo` 和 `keycloak`。它管理 Session、存取權杖與更新權杖，不轉送人員憑證。三個本機服務使用啟動時產生的臨時共用密鑰，無法藉此辨別個別服務。正式環境可依附錄 E 讓各服務以自己的帳號取得指定受眾的權杖，由接收端查驗授權範圍。切勿把人員權杖或瀏覽器提供的角色存進背景工作，留待日後出單。

## 10.7 基本訓練結業題

**情境**　保單服務離線 30 分鐘。已經核准的案件共有 3,000 件。維運同事打算把三千件全部改回核保待辦，讓核保人員明天重新簽核。你會如何處理？

先區分已核准的業務事實和仍未完成的出單工作。保留原簽核結果，按操作 ID 查保單服務及工作狀態。核對已成功的案件，修復回覆或補登。對尚未出單、可以安全重試的案件分批恢復，監看對方負載。結果相互矛盾的案子交人工查核。不要直接修改引擎資料表。

**基本訓練到這裡完成。** 請試著說明最後一次提交在哪裡、重試的單位是什麼、如何證明只出了一張保單。進階篇將示範讓這三千件先排隊，等服務恢復後接續處理。

---

<a id="chapter11"></a>

# 第 11 章　從同步呼叫走向事件驅動架構

**進階選讀**　從這章起才需要 Kafka。前十章的專案不用修改。建議先把 `nb-microservices-rest` 停下來，保留它的資料，稍後可以回頭比較。

保單服務排定停機半小時。新契約部門接受晚一點拿到保單號碼，但希望核保人員可以繼續簽核。維運人員則希望保單系統恢復時，能控制每分鐘處理幾件，不要讓大量重試同時湧入。

第 10 章的非同步 Job 已經讓核保員能離開畫面。還缺什麼？當服務持續無法連線，工作可能耗盡重試次數，流程團隊得知道保單系統何時恢復、哪些出單工作需要恢復執行。這一章將「提出出單要求」和「真正開始出單」分開安排。

## 11.1 先比較三種等待方式

| 做法 | 等待期間留下什麼 | 保單服務停機時 |
|---|---|---|
| 在人工任務的同步後續步驟呼叫 HTTP | 可能仍有瀏覽器要求與資料庫交易 | 使用者可能等待到逾時，連核准也回滾 |
| 第 10 章的背景 Job 呼叫 HTTP | 已提交的核准與工作 | 每次執行仍要等 HTTP，重試可能耗盡 |
| 這一篇的命令與回覆 | 持久化的命令、流程訂閱與消費進度 | 先保留待處理資料，服務恢復後按進度接續 |

若服務很快、可用性高，而且呼叫端必須立即知道結果，REST 仍然合適。引入 Kafka 後，多出訊息格式、保留期限、存取權限、積壓量與異常訊息的管理責任。使用者畫面也要能表示「已受理，待出單」。

假設停機期間累積了 3,000 件，恢復後每分鐘可處理 150 件，同時每分鐘仍有 50 件新案進來。穩定條件下每分鐘淨消化 100 件，大約需要 30 分鐘清完。若處理量只有每分鐘 50 件，單靠排隊無法縮短積壓。估算時也要納入重送、下游限流及等待補正的件數。

## 11.2 把命令和事件放到時間軸上

**命令（Command）** 表達希望某個負責者做一件事，例如「請建立保單」。接收端仍有權拒絕。**事件（Event）** 描述已經發生的事，例如「保單已建立」或「這次出單已被拒絕」。訂閱者可以有很多個，不能讓每個訂閱者都各建一張保單。

![圖 11-1　分割區內的位移與兩個消費者群組各自的讀取進度](figures/11-offset.svg)

本書使用一個簡單的 `Note` 格式。`op=ISSUE` 且 `result=REQUEST` 是命令，回覆仍保留 `op=ISSUE`，但換成自己的識別碼，結果填保單號碼或 `REFUSED`。實務上也可以把事件類型明確命名為 `PolicyIssued` 與 `PolicyIssueRefused`。無論用哪種格式，都要能回答「這個結果屬於哪一次要求」。

最常混淆的兩個成功訊號如下。

- 發布者拿到 Kafka 的寫入確認。本例設定 `acks=all`，分割區的領導副本須等所有同步副本（ISR）確認。本機只有一個副本，這份確認無法證明另一台主機也保存了訊息。
- 流程收到保單服務的正式回覆，核對成功並寫回本地。現在才能把出單視為完成。

第一個訊號可能比第二個早半小時。若介面要顯示進度，收到寫入確認後可以標示「已送出命令，等待結果」。隨書工作台在保單號碼回填前，會一直顯示「尚無模擬保單號碼」。

## 11.3 用主題、分割區和位移定位一筆紀錄

先想像一份只能往後追加的交易紀錄。Kafka 把相關訊息歸入同一個主題（Topic）。一個主題可分成多個分割區（Partition），各自維持紀錄的順序。負責保存及提供這些紀錄的伺服器稱為 Broker。

| 名詞 | 在出單案例中的意思 | 常見誤讀 |
|---|---|---|
| Producer | 把出單命令寫進 Kafka 的發布者 | 發送完成就代表出單成功 |
| Record Key | 要保書編號，用來協助選擇分割區 | 相同 Key 會自動去除重複訊息 |
| Offset | 某個分割區內的紀錄位置 | 跨 Topic 唯一的流水號 |
| Consumer | 讀取紀錄並呼叫業務服務的程式 | 只要讀到，業務資料就已提交 |
| Consumer Group | 合作處理同一份工作、共用一組消費進度的成員 | 所有成員都會各收到同一筆 |
| Committed Offset | 群組重啟時通常要接續讀取的位置 | 最後一張已完成的保單號碼 |

假設圖中分割區 P0 有 40、41、42 三筆。群組 A 完成 40、41，提交的位置是 42。群組 B 只完成 40，提交 41。兩個群組互不覆蓋。群組 A 的進度不會把群組 B 還要讀的資料刪掉。資料是否仍在，另受保留期限、容量和清理策略影響。

傳統的共享工作佇列通常讓其中一位工作者處理訊息。Kafka 的同一個群組也能分工，另外的群組還可獨立閱讀同一段紀錄。例如保單系統負責建立保單，分析系統應訂閱已出單的事實，避免拿一份命令再去執行出單。

同一個 Topic 在分割方式穩定、Key 相同且使用一致分割策略的前提下，可以讓同件資料落到同一分割區。跨 Topic 沒有共同的先後順序。不同執行緒並行處理也可能改變完成順序。詳見 [Kafka 設計說明](https://kafka.apache.org/42/design/design/)。

## 11.4 第一個實驗　只發一筆，先不要出單

從書籍根目錄執行。使用 Docker Compose 啟動單節點 Kafka。第一次下載與啟動需要一些時間。若 Docker 尚未就緒，可先讀[附錄 F](#appendix-f)。

```bash
cd code-examples/nb-microservices-kafka
docker compose -f kafka.yml up -d broker
./gradlew clean bootJar
python3 lab.py lesson
```

這個實驗用一個獨立的練習 Topic，啟動流程服務的 Spring Boot 應用程式，發出一筆 `READY`，收到後驗證位置。無須開瀏覽器。請找一行類似以下的輸出，前綴是每次自動產生的識別碼。

```text
LESSON_OK topic=nb1234567890.practice partition=0 offset=0 key=NB-1101 value=READY
```

打開 [FirstMessage](code-examples/nb-microservices-kafka/workflow-service/src/main/java/com/example/insurance/nb/FirstMessage.java)。`KafkaTemplate.send` 交回一個 Future，呼叫端可以決定何時等待結果。這裡分兩次等待。呼叫 `send` 取得 Future 後，最多等 15 秒取得寫入確認，再用另一個 Future 最多等 30 秒取得消費者讀到的位移。

```java
var meta = producer.send(practice.name(), "NB-1101", "READY")
        .get(15, TimeUnit.SECONDS).getRecordMetadata();
long offset = received.get(30, TimeUnit.SECONDS);
```

`meta` 是寫入確認的中繼資料。`received` 則要等消費者讀到相符的 Key 和內容，才會提供位移。接收方法在另一條執行緒上執行。

```java
@KafkaListener(topics="${LAB_ID}.practice", groupId="${LAB_ID}.reader")
public void read(ConsumerRecord<String,String> r) {
    if ("NB-1101".equals(r.key()) && "READY".equals(r.value()))
        received.complete(r.offset());
}
```

本次只有一個 Partition、全新的 Topic 和一筆紀錄，所以可以直接對照兩個 Offset。若改成三個分割區，至少要連同 Topic 與 Partition 一起比對。若要判斷兩個投遞是否代表同一次業務操作，還要看業務識別碼。

練習用的 `CompletableFuture` 只活在目前 JVM 裡。把它換成等待數天的核保案，重啟就會失去關聯。下一章把這段等待改成 Flowable 持久化的訊息訂閱。

## 11.5 進階專案的主題與服務如何對應？

[建置檔](code-examples/nb-microservices-kafka/build.gradle.kts) 由 Spring Boot 4.1.3 的 BOM 管理 Kafka 相依套件。只有流程服務載入 Flowable。三個參與服務共用命令驗證與去重程式，各自實作業務動作。共用程式碼不代表共用資料庫。

| Topic 尾碼 | 誰寫入 | 誰處理 |
|---|---|---|
| `.underwriting` | 流程服務 | 核保服務檢核核決層級 |
| `.application` | 流程服務 | 新契約服務保留或釋回額度 |
| `.policy` | 流程服務 | 保單服務出單或查詢 |
| `.workflow` | 三個參與服務 | 流程服務接收處理結果 |
| `.dlt`（死信主題，Dead Letter Topic） | 各服務的錯誤處理器 | 供維運查核，沒有自動重播 |
| `.practice` | 本章的練習發布者 | 僅 `lesson` 模式的練習讀取者 |

每個模式有自己的前綴。`demo` 和 `keycloak` 各自保存於 `.lab` 之下，避免兩次練習互相讀到對方的結果。這是本機教學上的資料分流，無法取代 Kafka ACL。

## 11.6 章末演算　把消費者加倍，會快一倍嗎？

假設 `.policy` 只有一個分割區，保單服務啟動三份，加入同一個一般消費者群組。平穩分派後，同一時間負責該分割區的只有一份。若擅自把三者改成不同群組，各群組將獨立讀取相同命令，三個資料庫也可能各自認為這是第一次出單。

本書刻意只用單分割區和單一服務實例，讓讀者先學會定位錯誤。要擴充吞吐量，再一起評估分割區數、每件業務所需的順序、共用的業務唯一性限制，以及下游能承受的負載。可查 [Spring Boot Kafka 整合](https://docs.spring.io/spring-boot/reference/messaging/kafka.html)。

---

<a id="chapter12"></a>

# 第 12 章　Flowable 與 Kafka 整合實戰

Cara 已經覆核 `NB-1201`。保單服務在一秒內就可能回覆，也可能明天才回。等待期間，JVM 得為每件申請保留一條執行緒嗎？如果今晚發版重啟，明早的回覆要交給誰？

第 7 章處理的是文件平台可能提早回覆。本章的出單命令由我們自己發起，因此可以多做一步。**先讓「等待這個回覆」和「準備發出這個命令」一起提交，才允許訊息離開流程服務。**

## 12.1 沿著一件 2,000 萬元的案件走一次

從第 11 章的 Kafka 專案根目錄執行。若剛跑完 `lesson`，Kafka 還會留在背景。重複執行第一個命令會確認容器處於運作狀態。

```bash
docker compose -f kafka.yml up -d broker
(cd ui && npm ci && npm run build)
./gradlew bootJar
python3 lab.py demo
```

在 `http://127.0.0.1:8181/` 依第 8 章切換身分。Amy 進件 `NB-1201`，Eve 和 Finn 各提供意見，Ben 核准，Cara 覆核。這一次先不補件，讓 Helen 能直接對照四筆人工決定和三個系統動作。若重跑相同模式，換一個新要保書編號。

![圖 12-1　從登記出單命令到喚醒 Flowable 的一次往返](figures/12-roundtrip.svg)

切換成 Helen，用受理時取得的流程實例 ID 查詢。人工決定在 `decisions`，跨服務結果在 `dispatch`。依業務順序整理後，成功的結果應如下表。

| 操作 ID | 中途可能看見 | 成功結果 | 哪個服務有最後決定權 |
|---|---|---|---|
| `NB-1201:CHECK:1` | WAIT | OK | 核保 |
| `NB-1201:RESERVE:1` | WAIT | HELD | 新契約 |
| `NB-1201:ISSUE:1` | WAIT | LAB-NB-1201 | 保單 |

重新整理時可能直接看到最終結果。`WAIT` 只表示流程還沒套用正式回覆，無法單從這個字判斷命令是否已發出。

## 12.2 從第 10 章的 Java 呼叫，改成流程圖上的等待

打開 [Kafka 版 BPMN](code-examples/nb-microservices-kafka/workflow-service/src/main/resources/processes/nb-master-process.bpmn20.xml)。前半段的會審、補件與職務分離維持不變。由原來的 `issue` 開始，將 `CHECK`、`RESERVE`、`ISSUE` 拆成三段。原節點 ID 保留下來，現在負責第一道核決檢核。

先看保留額度這一步。以下節錄 Kafka 版模型中相鄰的節點。

```xml
<serviceTask id="reserve" name="保留受理額度"
             flowable:delegateExpression="${sendCommand}"/>
<sequenceFlow id="r1" sourceRef="reserve" targetRef="waitReserve"/>
<intermediateCatchEvent id="waitReserve" name="等額度保留">
  <messageEventDefinition messageRef="msgRESERVE"/>
</intermediateCatchEvent>
```

在 `definitions` 下面，另有一行宣告。

```xml
<message id="msgRESERVE" name="NB_RESERVE_RESULT_V1"/>
```

`messageRef` 指向 XML 中的 ID。Java 在執行時以 `name` 查詢。這兩個值都沒有指向 Kafka Topic。BPMN 知道正在等待哪一種訊息，Kafka 知道紀錄要送到哪一條資料流，兩者的對接由應用程式負責。

[SendCommand](code-examples/nb-microservices-kafka/workflow-service/src/main/java/com/example/insurance/nb/SendCommand.java) 依活動 ID 決定動作，從流程變數取保額、分流與主管結果。`dispatch.create` 先寫入要核對的命令，再由 `bus.enqueue` 寫入待送訊息。兩次都是本地 SQL。引擎接著進入 `waitReserve`，建立訂閱。到這裡才一起提交。

## 12.3 為什麼不能直接在 Delegate 呼叫 send？

請在紙上寫兩條執行緒。流程執行緒 A 剛把命令送往 Kafka，還沒走到 `waitReserve`。服務執行緒 B 馬上處理完成。回覆經 Consumer 進入另一條連線，查不到訂閱。即使 A 已建立訂閱，只要交易未提交，B 也可能看不見。

| 寫法 | 回覆會不會早於訂閱提交？ | 當機或回滾的風險 |
|---|---|---|
| Delegate 直接發送 | 可能發生 | 還要考慮訊息已送出、資料庫卻回滾 |
| 只在提交後的記憶體回呼發送 | 不會，等待點已提交 | 回呼執行前當機，命令可能消失 |
| 同交易寫入待送表，由另一個發布者讀取 | 不會，發布者只讀取已提交的資料 | 重啟後仍能查到待送紀錄 |

最後一種就是下一章的 Transactional Outbox。對於 `CHECK`、`RESERVE`、`ISSUE`、`RELEASE`，命令和訂閱都在同一筆交易內建立。第 12.5 節的 `QUERY` 只供查核，沒有對應的流程訂閱。如果合作夥伴可以主動發送事件，仍要像第 7 章那樣設計先收件、稍後再關聯的路徑。

## 12.4 如何找到唯一正確的等待點？

假設有兩件保單同時在 `waitIssue`。只用訊息名稱會找到兩筆。只拿流程實例 ID，也無法保證該流程裡沒有多條分支在等待。請看 [ResultListener](code-examples/nb-microservices-kafka/workflow-service/src/main/java/com/example/insurance/nb/ResultListener.java) 的核心。

```java
String name = "NB_" + answer.op() + "_RESULT_V1";
var waiting = runtime.createExecutionQuery()
        .processInstanceId(p.pid())
        .messageEventSubscriptionName(name)
        .singleResult();
if (waiting == null)
    throw new IllegalStateException("no matching subscription");
var vars = answer.result().startsWith("LAB-")
        ? Map.<String,Object>of("outcome",answer.result(), "policyNo",answer.result())
        : Map.<String,Object>of("outcome",answer.result());
runtime.messageEventReceived(name, waiting.getId(), vars);
```

這段程式只處理能推進流程的回覆。`QUERY` 在寫入查核紀錄後就返回。

進入這段程式前，消費者先比對 Record Key 和要保書編號，以案件、動作、版本組成操作 ID，鎖定 `dispatch` 的原命令，核對回覆，再查收件紀錄（Inbox）。以 `ISSUE` 為例，首次收到有效回覆時，消費者先更新 `dispatch`。若已出單，還會寫入 `nb_case.policy_no`，再嘗試喚醒流程。找不到訂閱時，這些異動會一起回滾。`p.pid()` 來自流程端自己的資料，外部系統不能指定要喚醒哪個流程。

| 識別值 | 例子 | 用途 |
|---|---|---|
| Business Key | `NB-1201` | 人員查案及業務對帳 |
| Operation ID | `NB-1201:ISSUE:1` | 多次傳送仍指同一個出單意圖 |
| Message ID | `NB-1201:ISSUE:1:RESULT` | 這個結果是否已經處理 |
| Process Instance ID | Flowable 建立 | 這一次流程的範圍 |
| Execution ID | 由訂閱查詢取得 | 真正接收訊息的執行路徑 |

`singleResult()` 查無資料會回傳 `null`，找到多筆就會失敗。本例每案每種動作只有一次。若要同時為兩位被保險人出單，操作 ID 還須納入被保險人或子案識別碼，並分別記錄對應的等待範圍。

要通知單一執行路徑，應使用[訊息事件與訂閱查詢](https://www.flowable.com/open-source/docs/bpmn/ch07b-BPMN-Constructs)，避免廣播給所有訂閱者。

## 12.5 出單超過一分鐘，怎麼辦？

`ISSUE` 比前兩段多一層。它把等待訊息放在 `issueWindow` 內嵌子流程，外面掛一個非中斷式計時器。

```xml
<boundaryEvent id="queryDue" attachedToRef="issueWindow"
               cancelActivity="false">
  <timerEventDefinition><timeDate>${queryAt}</timeDate></timerEventDefinition>
</boundaryEvent>
```

`SendCommand` 登記 `ISSUE` 時，將 `queryAt` 設為 60 秒後，故障測試則為 6 秒。這段時間包含命令留在待送表的時間。先收到正式結果，子流程就結束並取消未觸發的計時器。若計時器先觸發，會排入一次 `QUERY`，原訂閱繼續等待。到期只代表可以執行，實際時間仍受排程與負載影響。

`QUERY` 讀取保單服務的操作紀錄，結果只寫回 `dispatch` 的查詢列。重送同一個查詢鍵會被去重，查不到更新的狀態。`UNKNOWN` 表示當下無法確認，不能據此釋回額度。查到保單號碼也只供對帳。若正式結果遺失，須查明原因，再重送原事件或依授權程序修復。

**動手預測**　流程已結束，查詢回覆才到，會出錯嗎？本例保留 `dispatch`，處理查詢回覆時不呼叫 `messageEventReceived`，無須再找等待點。若計時器與正式結果同時競爭，仍須處理鎖定衝突與交易重試。

## 12.6 權限從哪裡來？

按 Ctrl+C 停止工作台，依附錄 E 執行 `./scripts/start-keycloak.sh`，再執行 `python3 lab.py keycloak`。兩種模式各有自己的資料目錄。請另建 `NB-1202`，依第 12.1 節完成會審。Ben 核准後，應看不到這件主管待辦。改由 Cara 登入並完成覆核，驗證第 8 章的職務分離規則仍有效。

[Note](code-examples/nb-microservices-kafka/shared/src/main/java/com/example/insurance/nb/Note.java) 只帶訊息 ID、案件編號、動作、保額、分流、主管結果與 `result`。BFF 的 Session ID、存取權杖與更新權杖都不進 Outbox 或 Kafka。系統在接受決定時驗證人員權限，之後由服務傳送命令，稽核才能分辨誰核准、哪個服務執行。

本機 Broker 使用明文連線，知道資料格式的人若能寫入主題，就可能偽造符合格式的結果。驗證欄位與核對待辦無法證明發布者身分。正式環境應隔離服務憑證、限制可寫入的主題並啟用安全通道。附錄 F 說明本例共用結果主題的額外限制。

假設結果已喚醒流程，JVM 卻在提交 Kafka 消費進度前當機，流程會再走一次嗎？下一章來驗證。

---

<a id="chapter13"></a>

# 第 13 章　可靠訊息傳遞與資料一致性

保單號碼是 `LAB-CRASH`。保單資料庫查得到，Amy 在工作台卻看不到保單號碼。值班同事打開 Kafka，也找不到這筆回覆。三個人看到的都可能是真的。

這章會在保單寫入之後、結果發出之前強制停止保單 JVM。重啟後，工作台應該能收到原保單號碼，無須再送一筆出單命令。要做到這一點，得讓資料庫記得「還欠別人一個回覆」。

## 13.1 兩次寫入，先做哪一個都可能出事

試著審查這一段**有缺陷的示意程式**。假設目前只有 JDBC 交易管理員。

```java
@Transactional
public void approve(String taskId, String no) {
    taskService.complete(taskId);
    kafkaTemplate.send("policy.issue", no, "ISSUE");
}
```

第一個風險是 `send` 通常先交回 Future，真正的失敗可能在方法返回之後才發生。第二個風險更深。即使改成 `send(...).get()`，Broker 確認以後，資料庫仍可能因衝突而無法提交。

| 故障瞬間 | 已經留下的事實 | 遺漏或矛盾的部分 |
|---|---|---|
| 先提交資料庫，還來不及發送 | 流程開始等待 | 若未留下待送紀錄，重啟後可能漏送命令 |
| 先發送成功，資料庫最後回滾 | 保單服務可以開始執行 | 本地沒有相應的等待狀態 |
| Broker 已收到，回覆在網路上遺失 | 遠端可能已有紀錄 | 發布者無法確定，重送可能產生第二筆 |

把兩個動作放進同一個 Java 方法，可以表達業務意圖。要讓兩邊在故障後仍能對得起來，還需要可復原的紀錄。

## 13.2 Outbox 把「應該發送」寫進同一筆交易

![圖 13-1　每個服務只提交自己的本地交易，虛線處允許重送](figures/13-outbox.svg)

[Bus](code-examples/nb-microservices-kafka/shared/src/main/java/com/example/insurance/nb/Bus.java) 有三個核心方法。先讀 `enqueue`。它要求呼叫端已經有一筆交易，漏掉外層交易就直接失敗。

```java
@Transactional(propagation=Propagation.MANDATORY)
public void enqueue(String target, Note note) {
    db.update("insert into bus_outbox(message_id,topic,app_no,payload) values(?,?,?,?)",
            note.id(), lab+"."+target, note.no(), json.writeValueAsString(note));
}
```

在流程端，這筆 SQL 和 `dispatch`、流程等待點一起提交。在保單端，同一個方法則負責把「已建立保單」的結果寫入保單服務自己的待送表。命令和回覆兩個方向都要有待送紀錄。漏掉回程，開頭那張已經成立的保單仍可能無法回報。

再讀 `publish`。排程器每輪選取最多 20 筆 `sent_at is null` 的資料，按排入時間及訊息 ID 讀取。逐筆等 Kafka 確認後才更新 `sent_at`。本輪結束後等 350 毫秒再跑。遇到第一筆發送失敗的紀錄時，`publish` 便結束這一輪。該筆紀錄仍未標記，下一輪會再試，排在後面的訊息也因此得等到下一輪。

請在下列兩行之間畫一條線。

```java
producer.send(row.topic(), row.no(), row.body()).get(8, TimeUnit.SECONDS);
// 如果程序在這裡終止，下一輪還會選到同一筆。
db.update("update bus_outbox set sent_at=current_timestamp where message_id=?", row.id());
```

這條線就是重複投遞的可能來源。送出確認和資料庫註記分屬兩個系統。允許重送之後，接收端也要能辨認相同的訊息。

第 4 章另有 `nb_outbox`，那是補件提醒的教學登記表，每筆提醒都有時效。本章實際輪詢的是 [bus_outbox](code-examples/nb-microservices-kafka/shared/src/main/resources/bus.sql)。兩個表的語意和發布機制不同，不能把出單命令當成過期提醒直接丟棄。

## 13.3 Inbox 把「看過這一筆」和業務結果一起提交

讀 [CommandListener](code-examples/nb-microservices-kafka/participant/src/main/java/com/example/insurance/nb/CommandListener.java) 的接收順序。先解析 JSON、驗證命令並比對 Key。接下來的一行同時牽涉三個動作。

```java
if (bus.first(c)) bus.enqueue("workflow", journal.execute(c));
```

把它展開來看，會比較容易識別各個故障點。

```java
boolean newMessage = bus.first(c);
if (!newMessage) return;
Note answer = journal.execute(c);
bus.enqueue("workflow", answer);
```

`@Transactional` 包住整個 listener 方法。Inbox、業務異動、`result_log` 與結果 Outbox 共用這個服務的 JDBC 交易。若新增保單失敗，同一筆交易剛寫入的 Inbox 紀錄也會回滾。若先把 Inbox 單獨提交，下次重送時會誤以為已經成功，反而永遠漏做。

| 再次收到的資料 | 行為 | 保護的對象 |
|---|---|---|
| 相同訊息 ID，解析後各欄位相同 | 直接返回，不重做業務操作，也不重建回覆 | 避免重複副作用 |
| 相同 ID，保額或案件不同 | 拋出錯誤，依規則隔離 | 避免把內容衝突誤認為正常重送 |
| 另換操作 ID，要求同一件再次出單 | 受操作規則及 `policy.app_no` 主鍵限制 | 保護真正的業務唯一性 |
| 上一次執行到一半已回滾 | 看不到已提交的 Inbox，可以重做 | 避免作業永久遺漏 |

如果保單已建立，流程卻遲遲收不到回覆，重送同一命令會在 `bus.first` 就返回。先檢查原結果的 Outbox 是否已送出，再查流程端的消費進度、Inbox 與死信主題。

隨書 [Note](code-examples/nb-microservices-kafka/shared/src/main/java/com/example/insurance/nb/Note.java) 刻意採取一個命令對一個最終結果。若需求增加「處理中、已完成、更正」等多筆合法事件，不可全部沿用同一個結果訊息 ID。應另定每個事件的識別碼、原始操作參照、事件版本及允許的狀態轉換。

## 13.4 先提交資料庫交易，還是先提交 Kafka 消費進度？

打開 [lab.yml](code-examples/nb-microservices-kafka/shared/src/main/resources/lab.yml)。消費者關閉自動提交，listener 使用 `ack-mode: record`。本書沒有啟用 Kafka 交易管理員。正常成功路線是下面的順序。

1. 消費者讀到分割區 P0、Offset 41。
2. 進入 Spring 代理，在本地資料庫交易內處理該筆紀錄。
3. 代理提交資料庫交易，將成功結果交回 listener 容器。
4. 容器依紀錄確認模式提交消費進度，下一次通常從 42 繼續。

若第 3 步後、第 4 步前當機，41 可能再出現。Inbox 已經存在，接收端可以安全結束這次重送。反過來，如果先提交進度才寫資料庫，當機後 41 可能直接被跳過。

這是成功路線的推演。失敗紀錄經錯誤處理器成功轉入 DLT 後，原群組也可能繼續往後讀。因此看到消費進度前進，還要查隔離訊息與業務表。參考 [Spring Kafka 的確認模式](https://docs.spring.io/spring-kafka/reference/kafka/receiving-messages/message-listener-container.html)。

## 13.5 三種保證，範圍各自到哪裡？

| 機制 | 能做到 | 還要另外設計 |
|---|---|---|
| 生產者冪等性 | 避免同一生產者工作階段內，協定層重試同一批次造成重複寫入 | 應用程式重啟後重新呼叫 `send`、上游重複要求 |
| Kafka Transaction | 在符合條件的 Kafka 讀取、處理、寫回情境中，一起提交輸出與消費進度 | JDBC 資料庫、外部 HTTP 副作用與消費者隔離設定 |
| 本地交易加 Outbox、Inbox | 已提交的業務結果有待發依據，重送可以辨識 | 保留期限、持續投遞、監控、對帳與人工復原 |

例如啟用 `enable.idempotence=true`，即使第一次發送已成功，若同一筆 Outbox 在應用程式重啟後再次交給 Producer，仍是一次新的發送。讀者常把「Producer 已開冪等」誤讀成「全公司只會建立一張保單」。要保證後者，還需要保單服務的資料庫約束。

Spring Kafka 也提供交易同步。若第一個資源已經提交，第二個資源才提交失敗，仍須有補救措施。參考 [Spring Kafka Transactions](https://docs.spring.io/spring-kafka/reference/kafka/transactions.html)、[Kafka 發布者參數](https://kafka.apache.org/42/configuration/producer-configs/)與 [AWS 的 Transactional Outbox 說明](https://docs.aws.amazon.com/prescriptive-guidance/latest/cloud-design-patterns/transactional-outbox.html)。

## 13.6 重試、隔離與重播的分工

[KafkaLab](code-examples/nb-microservices-kafka/shared/src/main/java/com/example/insurance/nb/KafkaLab.java) 對適合重試的接收錯誤使用 `FixedBackOff(500, 2)`。第一次處理失敗後，最多再試兩次，每次間隔約半秒。被分類為不可重試的錯誤可以直接交給復原處理器。超出嘗試次數後，將原紀錄送到以 `.dlt` 結尾的死信主題。若送 DLT 也失敗，設定會要求發布失敗向上傳遞。詳見 [Spring Kafka 錯誤處理](https://docs.spring.io/spring-kafka/reference/kafka/annotation-error-handling.html)。

這組設定只適用於 Kafka 監聽器。Outbox 因 Broker 停機送不出去時，是發布排程器稍後再試。Flowable 的非同步工作失敗則由引擎的非同步執行器（Async Executor）處理。三者不能合併算成「整個系統最多重試三次」。

在死信主題（DLT）發現一筆紀錄時，先保存原 Topic、Partition、Offset、Key、錯誤原因與關聯 ID。檢查業務交易是否已提交、等待點是否仍有效、先前有無相同操作，再決定能否使用原訊息重播。如果內容本身有誤，原封不動重送只會再次失敗。需要更正內容時，保留原始事件與修正依據，經授權後依版本契約處理。

## 13.7 收件紀錄要保留多久？

**問題**　每天清除七天以前的 Inbox 來省空間。營運單位卻允許月底把整個月份的訊息重新播放，會發生什麼事？

前幾週的訊息可能被判定為第一次收到。保單主鍵或許攔得住重複出單，沒有唯一性限制的通知或其他副作用卻可能再做一次。去重資料的保留期間要涵蓋最大重播期間、延遲及復原作業，關鍵業務還需要長期唯一性限制。

本例每個服務各自只有一個發布者，失敗列可能擋住後面的資料，待送表也沒有清理工作。若改成多節點，還要設計索引、領取與到期釋放、同案件順序、退避、最久未送出的訊息已等待多久和隔離區告警。單純多開幾個排程器會讓同一筆更容易被同時取走。

下一章換一個方向。所有訊息都已正確送達，保單服務卻回覆「拒絕出單」。這種情況再重送十次，可能也得不到想要的結果。

---

<a id="chapter14"></a>

# 第 14 章　Saga 與分散式交易

新契約服務已替案件保留 2,000 萬元的受理額度。十分鐘後，保單服務明確回覆無法出單。查新契約服務，額度仍是「已保留」。查保單服務，卻顯示「未出單」。這兩筆紀錄都正確，但若流程停在這裡，受理額度就會一直被占用。

我們需要一個能回答「現在該由誰做哪一步」的協調機制。更重要的是，下一步也可能失敗。流程要記得自己走到了哪裡，知道哪些動作仍有義務完成。

## 14.1 每一步各自提交，失敗後如何補償？

Saga 把跨服務的業務拆成多個各自提交的本地交易。後續無法繼續時，依業務規則執行補償。已提交的事實依然存在。補償會增加新的事實，例如「先前保留的額度已經釋回」。

| 動作 | 哪個服務提交 | 成功後留下什麼 | 後面失敗時怎麼辦 |
|---|---|---|---|
| CHECK | 核保 | 這次核決層級檢核結果 | 保留結果供查核，沒有要歸還的資源 |
| RESERVE | 新契約 | 一筆 HELD | 確認出單被拒絕後，發 RELEASE |
| ISSUE | 保單 | 一張保單，或一筆明確拒絕的結果 | 若已建單，先取得保單系統的正式狀態 |
| RELEASE | 新契約 | 原紀錄變成 RELEASED | 查明失敗原因，依原操作 ID 繼續完成補償 |

請看第一列。並非每個步驟都要有一個相反動作。把已經完成的核保決定刪除，會破壞「當時是誰根據什麼資料做出決定」的證據。

## 14.2 由誰決定下一步？

**集中協調（Orchestration）** 由協調者保存整體進度，明確發出下一道命令。**事件協作（Choreography）** 則讓各服務依已發生的事件自行決定動作。兩種方式都能使用 Kafka。

| 設計問題 | 集中協調 | 事件協作 |
|---|---|---|
| 誰知道現在應該出單？ | 流程服務收到額度保留結果，決定發出命令 | 保單服務訂閱額度已保留的事件，依規則判斷 |
| 誰發起釋回？ | 流程服務收到明確拒絕後發出命令 | 新契約服務訂閱出單拒絕事件 |
| 加入主管特別覆核 | 在流程圖增加可見的等待與條件 | 需修改相關事件契約與參與者判斷 |
| 故障後如何查案？ | 先查流程等待點，再查參與者的權威紀錄 | 依關聯 ID 串回各服務已處理的事件 |

本書把人工核保、主管覆核、出單與補償放在同一張可追蹤的流程圖上。若日後加入管理報表或通知分析，可以在出單成功後另外發布業務事件，各訂閱者自行處理。報表暫停更新，通常不需要因此撤回保單。實際哪些結果屬於結案必要條件，仍須由業務負責人決定。

可延伸閱讀 [AWS Saga 集中協調模式](https://docs.aws.amazon.com/prescriptive-guidance/latest/cloud-design-patterns/saga-orchestration.html)。

## 14.3 在 BPMN 上找到真正的補償起點

![圖 14-1　出單結果未定、成功及明確拒絕時的三條處理路徑](figures/14-saga.svg)

打開 [nb-master-process.bpmn20.xml](code-examples/nb-microservices-kafka/workflow-service/src/main/resources/processes/nb-master-process.bpmn20.xml)，從 `issueResult` 的兩條有條件順序流開始閱讀。回覆先由 Java 核對，再把 `outcome` 交給流程。正常情形只有兩種正式結果。

- Java 先核對號碼是否等於 `LAB-` 加上本案編號。通過後，閘道以 `outcome.startsWith('LAB-')` 判斷成功，前往 `issued`。
- `REFUSED` 表示保單服務已確認這次操作沒有建立保單，流程要求釋回額度。

另外有一條預設路徑到 `hold`。當 `outcome` 能正常求值、卻不符合任一條件時，流程才會走這條路。變數缺漏或型別錯誤仍可能使運算式求值失敗。若收到格式錯誤或前後內容不一致的訊息，可能在進入閘道前就被 Listener 拒絕，最後落到 DLT。這兩種異常需要分開查。

```xml
<sequenceFlow id="refusal" sourceRef="issueResult" targetRef="release">
  <conditionExpression xsi:type="tFormalExpression">${outcome == 'REFUSED'}</conditionExpression>
</sequenceFlow>
<serviceTask id="release" name="補償，釋回保留額度"
             flowable:delegateExpression="${sendCommand}"/>
```

後面還有 `waitRelease`。發出釋回要求只完成了一半。流程要收到 `RELEASED`，才能交給內勤對帳。這裡刻意使用一般服務任務、訊息捕捉事件及排他閘道，把每一步補償明確畫出來。BPMN 也有專門的 Compensation Event 與補償處理器。本例沒有使用這些標記，亦沒有假設引擎會自動回滾遠端 HTTP 或 Kafka 作業。

核決層級若一開始便得到 `DENIED`，還沒有任何額度被占用，模型會直接進入人工查核。不要為了路徑一致，就發一筆無物可還的釋回命令。

## 14.4 把補償當成要獨立測試的業務功能

[Reservation](code-examples/nb-microservices-kafka/application-service/src/main/java/com/example/insurance/nb/Reservation.java) 的資料修改有三個條件。要保書編號正確、保額相符、原狀態仍是 `HELD`。

```sql
update reservation set state='RELEASED'
where app_no=? and amount=? and state='HELD'
```

預期只更新一筆。零筆可能表示編號錯誤、金額不符或早已釋回，須查明原因。重送原命令時，Kafka 版用 Inbox 去重，REST 版從 `result_log` 回傳原結果，都不會再釋回一次。

若每次補償都直接加回 2,000 萬元，重送一次就多釋出 2,000 萬元。實務上可在同一筆本地交易中更新占用明細、調整總額，並寫入去重紀錄與結果 Outbox。隨書範例只記占用明細，未調整總額。

## 14.5 有三種失敗特別容易判斷錯誤

### A　沒有收到回覆

保留 `waitIssue` 訂閱，查 `ISSUE` 操作 ID、結果 Outbox、消費進度及 DLT。已有保單號碼就優先修復回覆管道。查無紀錄時仍可能有命令在排隊或執行，不能推論已拒絕出單。

### B　保單系統已經回覆 REFUSED，但新契約服務停機

此時只等 `RELEASE` 的回覆 `RELEASED`，無須重送出單命令。停機過久應對待釋回案件發出警示。服務恢復後，先查命令處理狀態與結果待送表，再決定重試哪一端。

### C　已出單，後續通知寄送失敗

確認出單並保留保單號碼。通知能獨立重送就只重送通知。涉及收費、撤銷、契約效力或客戶權益，須依公司核定程序處理。教學模型未實作保單撤銷，也不會逾時自動撤銷。

## 14.6 實作　跟著一件拒絕案走到底

用第 12 章的工作台，Amy 送件 `REFUSE-1401`，保額輸入 `3000000`，取消勾選「告知需人工檢視」。編號以 `REFUSE-` 開頭會觸發 [Policy](code-examples/nb-microservices-kafka/policy-service/src/main/java/com/example/insurance/nb/Policy.java) 的教學條件。受理與核決檢核都通過，保單服務卻明確拒絕出單。

1. 複製流程 ID。Helen 查詢 `dispatch`，應看見 `CHECK=OK`、`RESERVE=HELD`、`ISSUE=REFUSED` 和 `RELEASE=RELEASED`。
2. 先別急著結案。`RESERVE` 那列為何仍是 `HELD`？那是當時保留成功的歷史回覆。新契約服務裡當前的 `reservation.state` 已經改為 `RELEASED`。
3. 切回 Amy，在「確認核心拒絕且未出單」待辦查核後送出「確認未出單」。Helen 再查同一個流程 ID，會多一筆 `CONFIRMED_NO_POLICY`。
4. 以第 15 章的測試 10 補上工作台看不到的證據。這項測試會先向內部查詢端點確認保單零張、占用已釋回，再完成內勤作業。

本例中，`REFUSED` 足以啟動釋回作業。`WAIT`、`UNKNOWN`、HTTP 逾時或 DLT 裡的一筆訊息都不足以授權釋回。

---

<a id="chapter15"></a>

# 第 15 章　微服務架構下的壽險新契約完整實作

這一次請把自己當成接手系統的值班工程師。上午九點，Amy 來電說昨天主管已經核准，今天仍然看不到保單。你有三分鐘做第一輪判斷。要先找核保主管、流程平台、Kafka 維運，還是保單系統？

本章有兩份劇本。第一份由七個人完成一件 2,000 萬元的雙軌件，確認權限與操作紀錄。第二份以不經人工核保的直通件模擬各種故障，確認跨系統復原。分開做，才能知道出錯的是人工授權，還是核准以後的出單作業。

## 15.1 先把系統跑起來

從書籍根目錄開始。請停止第 8、10 或 12 章尚在執行的工作台。相同的連接埠讓三套範例可以沿用同一個 Keycloak 用戶端設定，每次只啟動其中一套。第一次啟動教學 Realm 請參照附錄 E。指令會沿用 Docker 版 `localhost:8280` 的教學 Realm。若用附錄 E 方式 B，略過啟動 Keycloak 的腳本。

```bash
cd code-examples/nb-microservices-kafka
docker compose -f kafka.yml up -d broker
(cd ui && npm ci && npm run build)
./gradlew clean bootJar
./scripts/start-keycloak.sh
python3 lab.py keycloak
```

看到 `READY keycloak` 後，開啟 `http://127.0.0.1:8181/`。只想使用模擬身分的讀者可略過 Keycloak 啟動腳本，把最後一行換成 `python3 lab.py demo` 走相同的操作。Keycloak 模式換人時，按工作台的登出，再於 Keycloak 確認，接著才換下一個帳號登入。教學密碼見附錄 E。請只填入虛構資料。

| 目錄 | 第一次閱讀先看什麼 |
|---|---|
| `workflow-service` | BFF 管理登入與權杖，`CaseDesk` 檢查人員權限，`SendCommand` 登記待送命令，`ResultListener` 套用回覆 |
| `underwriting-service` | [CheckApproval](code-examples/nb-microservices-kafka/underwriting-service/src/main/java/com/example/insurance/nb/CheckApproval.java) 依保額與主管結果再檢核 |
| `application-service` | `Reservation` 負責保留與釋回 |
| `policy-service` | `Policy` 唯一能建立保單，也能查詢過去的出單結果 |
| `participant` | 三個參與服務共用的接收、執行與操作紀錄 |
| `shared` | 命令資料結構、發布器、Inbox、Topic 及失敗處理設定 |
| `ui` | 同一套 Vue 3 工作台，登出、切換身分與稽核查詢 |

`participant` 與 `shared` 是共用的 Java 原始碼目錄。前者編進三個參與服務的 JAR，後者編進全部四個服務的 JAR。讀者應看到四個服務程序，沒有第五個資料庫代理服務。啟動後不要覆蓋正在執行的 JAR。修改程式時先停止工作台，重新建置後再啟動。

## 15.2 劇本一　讓每個人只能做自己的工作

新要保書使用 `NB-1501`。保額 2,000 萬元，勾選「告知需人工檢視」。要開第二次演練，請換新編號。以下的序號是操作順序。

| 順序 | 操作 | 核對 |
|---|---|---|
| 1 | Ben 先登入 | 沒有進件表單。直接送出要求也必須被拒絕 |
| 2 | Amy 建立新契約，記下流程 ID | 路由為 DUAL，這時還不能出單 |
| 3 | Eve 完成醫務意見，選無疑慮 | Ben 仍未取得核保待辦 |
| 4 | Finn 完成財務意見，選有疑慮 | 兩條分支都到齊，北區核保人員可以看見待辦 |
| 5 | Dan 登入 | 南區核保角色無法處理這一件 |
| 6 | Ben 要求補件，Amy 確認收訖 | 第二輪核保使用新的任務 ID |
| 7 | Ben 核准 | 他兼具主管角色，仍看不到這件申請的覆核待辦 |
| 8 | Cara 覆核通過 | 人工階段完成，開始背景作業 |
| 9 | Amy 重新整理我的送件 | 最後應見 `LAB-NB-1501` |
| 10 | Helen 依流程 ID 查詢 | 六筆人工決定，另外有三個正常跨服務結果 |

畫面上的三個系統結果應為 `CHECK=OK`、`RESERVE=HELD` 及 `ISSUE=LAB-NB-1501`。若出單超過查詢期限，還可能多一筆 `QUERY`。六筆人工決定是醫務、財務、第一輪核保、收件、第二輪核保、主管覆核。拒絕存取沒有改變業務狀態，不能把它混入六筆簽核。

自動測試會為每位人員準備獨立瀏覽器環境。先用 Ctrl+C 關閉手動演練，再執行下列指令。以下使用已安裝的 Chrome。也可以先執行 `(cd ui && npx playwright install chromium)`，再省略 `PW_CHANNEL=chrome`。

```bash
PW_CHANNEL=chrome python3 lab.py browser-demo
PW_CHANNEL=chrome python3 lab.py browser-keycloak
```

[瀏覽器劇本](code-examples/nb-microservices-kafka/ui/tests/desk.spec.js) 每次建立新案件，另外送出 Ben 進件、Dan 跨區核保及 Ben 自行覆核三次未授權要求，逐一確認收到 `403`。它會檢查畫面是否出現 `LAB-` 開頭的號碼，以及稽核紀錄是否有六筆決定。若要核對實際保單資料表有幾張，接著跑第二份劇本。

## 15.3 劇本二　讓系統在不同位置失敗

使用相同專案。前一步的瀏覽器腳本結束時會自行停止四個 JVM。下列命令需要 Docker，無須 Keycloak。

```bash
python3 lab.py verify
```

[啟動程式](code-examples/nb-microservices-kafka/lab.py) 會建立新的暫存資料夾、隨機命名的 Compose 專案與專用 Kafka 測試磁碟區（volume）。測試 Broker 使用 29092，平常練習用的 19092 不受停機測試影響。故障演練只會停止自己開出的 Java 子程序與測試 Broker。請保留它列出的暫存路徑，結束時測試 Broker 與測試磁碟區會移除，服務日誌與 H2 檔案留在該路徑供查核。

[scenarios.py](code-examples/nb-microservices-kafka/scenarios.py) 透過 HTTP 建立 保額 300 萬元、`disclosureFlag=false` 的直通件。若省略旗標，進件會被拒絕。測試會先等到指定狀態出現，才進行下一步。同一件申請可用來驗證多種情境，因此 12 個情境只建立 8 個主流程。實際所需時間視電腦與容器狀態而定。

| 編號 | 故障或操作 | 通過前必須有的證據 |
|---|---|---|
| 01 | 正常新契約 | 工作台有正確保單號碼，保單服務查到一張 |
| 02 | 停止測試 Broker 後進件 | 日誌出現 `PUBLISH_PENDING`，檢核仍在 WAIT，啟動後完成出單 |
| 03 | 停止保單服務 | ISSUE 等待中，恢復後只有一張 |
| 04 | 再送原出單命令 | 保單端確實收到重複訊息，筆數維持一 |
| 05 | 先暫停結果發布，等保單提交後強制結束保單 JVM | 流程仍在等待，重啟後取回原號碼 |
| 06 | 喚醒流程後立即製造唯一鍵錯誤 | 回滾後能以相同訊息重新喚醒，保單仍只有一張 |
| 07 | 再送已完成的成功事件 | 流程服務記下 `DUPLICATE`，保單號碼不變 |
| 08 | 保單服務離線超過縮短的期限 | `dispatch` 中 QUERY 和 ISSUE 都是 WAIT，恢復後兩個結果都能查到 |
| 09 | 發送錯誤 JSON，另送同 ID 不同金額 | 真的從 DLT 讀到兩筆，沒有新增保單 |
| 10 | 保單服務明確拒絕 | 查到零張、額度已釋回，人工確認後待辦消失 |
| 11 | 保單服務離線時重啟流程服務 | 同一個流程 ID 仍在等待，恢復後能接住回覆 |
| 12 | Ben 越權進件，Amy 越權查稽核 | 兩次 403，沒有建立違規案件，日誌有拒絕 Ben 的紀錄 |

## 15.4 深入還原測試 05 與 06

**測試 05** 的做法是先讓保單發布器看到 `pause-publisher` 檔案，暫停對外發布。保單 Consumer 仍然可以處理命令。等查詢端點讀到一張保單，流程端仍顯示 `WAIT`，才強制終止這個測試子程序。移除暫停標記並重啟同一資料目錄後，就可以靠已提交的 Outbox 補送。

**測試 06** 換成流程服務發生故障。第一次接到 `ROLLBACK` 的出單成功結果時，程式已經執行 `messageEventReceived`，這時刻意再插入同一個 Inbox 主鍵。唯一鍵衝突會使本地交易失敗。第二次處理若先前的 Inbox 已獨立提交，就會提早返回。若等待點已經獨立消失，就會找不到訂閱。正常結果是兩者都回滾，再由同一筆結果成功推進流程。若在 `ROLLBACK` 也看到 `QUERY`，代表當時等候時間超過 6 秒。查詢不會取代 `ISSUE` 的正式回覆。

這兩個測試故意把故障放在交易界線的兩側。05 靠「先前提交的資料還在」復原，06 靠「這次尚未提交的資料一起撤回」復原。要解釋差別，請回到第 9 章的兩個核准實驗。

## 15.5 值班時的查核順序

![圖 15-1　依最後一個已知結果選擇下一個查核位置](figures/15-triage.svg)

先找要保書編號、流程 ID、最後一筆人工決定及操作 ID。不要只看 UI 的「尚無模擬保單號碼」。在測試暫存目錄內，可從 `workflow/app.log`、`policy/app.log` 查發送失敗、資料庫錯誤或重複處理。若要練 SQL，先等腳本結束後，用相符版本的 H2 工具以唯讀方式連到各自的檔案。以下查詢分別在兩個不同的資料庫執行。

```sql
-- 流程資料庫
select op_id, outcome from dispatch
 where op_id like 'CRASH:%';

-- 保單資料庫
select app_no, policy_no from policy where app_no = 'CRASH';
select message_id, queued_at, sent_at from bus_outbox
 where app_no = 'CRASH';
```

重啟補送完成之後，`sent_at` 應已有時間。事後查表只能看到恢復後的狀態。測試特別在故障當下先斷言保單已存在、流程仍等待，補上這段事後看不到的證據。

| 現象 | 先查 | 不宜立即採取的動作 |
|---|---|---|
| 沒有跨服務紀錄 | 是否已完成必要的人工關卡、流程 Job 與死信 | 重複啟動同一件 |
| 命令等待，待送列尚未標記 | 發布者、Broker、是否已收到寫入確認 | 重新核准 |
| 保單已有號碼，流程仍等待 | 回覆 Outbox、消費進度、DLT、訂閱關聯 | 再建一張或釋回額度 |
| 確認 REFUSED，尚未 RELEASED | 新契約服務的占用紀錄與釋回結果 | 宣告補償完成 |
| 消費進度正常，單件仍未完成 | 原始內容、DLT、案件等待點與查詢結果 | 任意回撥整個群組的 Offset |

## 15.6 這套練習距離正式上線還有哪些工作？

這套專案使用本機 H2 檔案、單一 Broker、每個主題一個分割區，每個服務各有一個發布者。重啟實驗驗證程序重新啟動後仍可找回資料。主機磁碟毀損、資料中心切換、跨區災難復原和連續高流量都沒有在此驗證。

進入公司環境前，先與相關團隊確認下列事項。

- **資料與版本**　正式資料庫的隔離層級、唯一性限制、結構遷移、既有流程版本及舊訊息相容性。禁止直接拿練習資料庫自動更新設定套用正式庫。
- **授權與個資**　服務憑證、主題權限、權杖受眾、金額與識別資料最小化、DLT 與日誌遮罩。教學用 H2、HTTP 和 Kafka 均不可放真實客戶資料。
- **維運**　最久待送時間、消費延遲、最久未結案時間、各階段失敗率、重播授權及對帳責任。補償本身也要有負責人與處理期限。
- **驗收**　以公司的資料庫、網路延遲、尖峰負載和實際授權規則重跑故障情境。測試證據要能指出故障前、故障中和復原後的狀態。

## 15.7 回答第一章的問題

「主管已核准」描述了一個人的決定。「流程已結束」描述一個流程實例。「保單已建立」由保單系統確認。三句話各自有證據，也可能在不同時間成立。

如果能在接到 Amy 的電話時，先分清這三句話，再找出還欠哪一份回覆、誰能處理、重試會不會重複執行，就能把本書的流程圖、程式與測試用在同一個真實的工程問題上。

---

<a id="appendix-a"></a>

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

測試與 `walkthrough` 不需要前端建置。要使用 HTTP，請選擇 [demo 設定](code-examples/nb-workflow-demo/src/main/resources/application-demo.yml) 或 [keycloak 設定](code-examples/nb-workflow-demo/src/main/resources/application-keycloak.yml)。兩種模式的啟動指令與 Vue 3 建置方式見[附錄 E](#appendix-e)。只有先建立 `ui/dist`，再執行 `bootRun` 或打包 JAR，才會附上工作台。若先前只有 API，請在前端建置完成後重啟 `bootRun`。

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

---

<a id="appendix-b"></a>

# 附錄 B　BPMN 2.0 讀圖與建模實務

拿到一張新契約流程圖時，先用手指從進件往右走。走到菱形，問「接下來會有幾條路？」走到圓角矩形，問「誰負責完成？」走到圓圈，問「發生了什麼事？」如果在某一步無法回答，通常已經找到規格還沒說清楚的地方。

BPMN 是 **Business Process Model and Notation** 的縮寫。它同時規範圖形、模型結構與執行語意。本附錄採用 [OMG BPMN 2.0.2 規格](https://www.omg.org/spec/BPMN/2.0.2/) 的基本符號，並把本書已在 Flowable 8 執行的部分與其他建模選項分開說明。想先學會讀圖，可以從本附錄讀起。

## B.1 看外框、再看記號、最後看連線

![圖 B-1，開始、中間、結束事件，兩種任務、兩種連線、三種閘道及預設線](figures/b01-symbols.svg)

**圖 B-1　新契約流程最常用的符號。** 本書用顏色輔助閱讀。即使印成黑白，仍可依線條、外框和內部記號辨識。

| 外觀 | 模型元素 | 讀圖時的問題 |
|---|---|---|
| 細單圈、雙圈、粗單圈 | 開始、中間、結束事件 | 是什麼啟動、影響或結束了這條路徑？ |
| 圓角矩形 | 活動，包含任務與子流程 | 誰做工作？完成的條件是什麼？ |
| 菱形 | 閘道 | 要選一條、開多條，還是等其他分支？ |
| 實線與實心箭頭 | 順序流 `sequenceFlow` | 同一流程內下一步去哪裡？ |
| 虛線、起點空心圓、開口箭頭 | 訊息流 `messageFlow` | 哪兩個參與者在交換訊息？ |
| 起點附近有短斜線的順序流 | 預設連線 | 其他條件都不成立時走哪裡？ |
| 點線關聯、文件形狀的資料物件 | 關聯與資料 | 這個步驟需要哪些資料或註解？ |

**三個菱形怎麼選？** 先看分流。× 是「只選一個」，＋ 是「全部都做」，○ 是「符合幾個就做幾個」。再看匯合。× 不等待，＋ 在本例等兩份，○ 只等本次仍可能到達的分支。第 B.5 節用同樣兩個送審條件跑出十二種組合，另示範一次接錯的結果。

普通的關聯線不能讓下一份待辦出現。把「要保書」的資料物件接到「人工核保」，只是在描述資料用途。要讓流程從進件走到人工核保，還要有順序流。

## B.2 任務、活動與等待點

Activity 是工作的總稱。Task 表示在這張圖裡不再細分的工作。Sub-Process 讓你打開一個活動，查看裡面還有哪些步驟。

| 類型 | XML | 新契約例子與注意事項 |
|---|---|---|
| 使用者任務 User Task | `userTask` | 人工核保。引擎建立待辦，等待完成命令 |
| 服務任務 Service Task | `serviceTask` | 登記提醒、呼叫模擬核心。是否非同步另由實作決定 |
| 人工作業 Manual Task | `manualTask` | 現場交付紙本。Flowable 不會因此自動建立可認領的工作項目 |
| 接收任務 Receive Task | `receiveTask` | 等待外部觸發。須定義如何定位等待中的 execution 及如何觸發 |
| 傳送任務 Send Task | `sendTask` | 表示向其他參與者送訊息，仍需相應的整合實作 |
| 商業規則任務 Business Rule Task | `businessRuleTask` | 表達由規則服務判定。要另外確認實際引擎的規則整合方式 |
| 指令碼任務 Script Task | `scriptTask` | 小型轉換。語言執行環境、權限與部署內容需另行管理 |

有個容易誤判的名字。「人工核保」雖然由人處理，若希望有人能在待辦清單認領它，就選 User Task。Manual Task 適合標示引擎無須管理的實體工作。若要等外勤完成拜訪才能前進，請建一個「確認拜訪結果」的使用者任務，或等拜訪系統回傳事件。

再看第 1 章的任務 A 與任務 C。圖上只有一個 `review`，但同一件申請第一次到達這裡、補件後又回來一次，就會有兩筆任務實例。讀圖時把「這是什麼工作」和「這是第幾次執行」分開。

## B.3 事件的三個維度

**第一個維度是位置。** 開始事件建立一條流程路徑。中間事件出現在流程中途，也可附著在活動邊界。結束事件代表抵達某個結果。

**第二個維度是方向。** 捕捉事件（catch）等待某件事發生，拋出事件（throw）表達某件事已發生。以信封為例，空心信封表示捕捉，實心信封表示拋出。要有實際的傳輸程式，信封圖示本身不會送出 HTTP 或把訊息寫入佇列。

**第三個維度是影響範圍。** 邊界事件發生時，要不要中斷它附著的活動？看外圈虛實線。計時器邊界事件可以中斷，也可以不中斷。兩者在 XML 中分別對應 `cancelActivity="true"` 與 `cancelActivity="false"`。錯誤邊界事件則一定會中斷所附著的活動。

![圖 B-2，補件收訖任務的虛線提醒計時器保留原任務，實線逾時計時器取消任務](figures/b02-timers.svg)

**圖 B-2　主流程的照會片段。** 由左方進入 `waitDocs`。正常完成時往右走。上方的非中斷計時器只增加一條路，下方的中斷計時器則取消等待。左右兩端的箭頭延伸到圖外其他節點。

| 事件 | 用法 | 常見誤解 |
|---|---|---|
| 計時器 Timer | 到指定時間、經過一段期間、按週期觸發 | 到期只表示具備執行條件，還需要背景工作者 |
| 訊息 Message | 將回覆送到特定收件者 | 只給訊息名稱不足以區分多件等待中的要保書 |
| 訊號 Signal | 預設可廣播給多個訂閱者 | 個別案件的病歷到件不宜用全域廣播 |
| 錯誤 Error | 把可預期的業務例外交給對應事件處理 | 一般 Java 技術例外不等於指定的 BPMN 錯誤 |
| 普通結束 None End | 結束抵達此處的路徑 | 其他平行路徑仍可繼續 |
| 終止結束 Terminate End | 終止所在作用域內的執行 | 放在最外層提醒分支，可能把仍在等補件的主線一起結束 |

假設把圖 B-2 的 `reminderEnd` 改成最外層的終止結束事件，第 4 天還能補件嗎？若第 3 天的提醒分支已走到這個事件，整個流程便會終止，補件待辦也會一併消失。

## B.4 參與者、泳池與泳道

**泳池（Pool）** 代表協作中的參與者。**泳道（Lane）** 在同一個流程內區分角色或責任。壽險公司可分成新契約作業、核保與主管三條泳道，同一條順序流可以跨越這些泳道。文件平台若被視為獨立參與者，就放到另一個泳池。

![圖 B-3，文件平台以訊息流通知壽險公司等待中的文件事件](figures/b03-message.svg)

**圖 B-3　第 7 章的協作視角。** 上方是未展開內部流程的泳池。下方是壽險公司的可執行流程。虛線在下方的訊息捕捉事件結束，接下來沿實線走到文件檢查。

同一個泳池裡的核保員和主管交接，用順序流。跨泳池交換資料，用訊息流。BPMN 不允許順序流跨越泳池邊界，也不允許用訊息流連接同一泳池內的兩個活動。可查閱 [OMG 規格第 9 章，尤其 9.4 節 Message Flow](https://www.omg.org/spec/BPMN/2.0.2/PDF)。

泳道表達責任歸屬，不會自動把組織帳號轉成候選人。圖 B-3 描述協作關係，實際的 [receipt-lab.bpmn20.xml](code-examples/nb-workflow-demo/src/main/resources/processes/receipt-lab.bpmn20.xml) 只部署下方流程。上方平台由測試模擬，兩者的關聯由 `ReceiptLab` 實作。

## B.5 用一個問題選擇閘道

先問「在分流當下，是否已經知道該走哪條路？」如果知道，就用資料條件分流。如果要看哪個事件先到，才考慮事件型閘道。

| 需求 | 閘道 | 分流行為 | 匯合時的考量 |
|---|---|---|---|
| 一般或雙軌，擇一 | 排他 XOR，菱形內 X，可省略 X | 只選一條 | 排他匯合來一條就通過一條，沒有同步能力 |
| 醫務與財務都要做 | 並行 AND，菱形內加號 | 打開全部出口 | 在本例等待兩個分支都到齊 |
| 可能做醫務、財務，或兩者 | 包容 OR，菱形內圓圈 | 所有成立的條件都走 | 等待仍可能抵達的分支，需仔細分析迴圈和可達性 |
| 先收到回覆或先逾時 | 事件型 Event-Based，常用圖示為雙圈內五邊形 | 在此例由先觸發的事件決定路徑 | 其餘競爭中的等待會被取消 |

![圖 B-4，一般人工件繞過並行分叉與匯合，雙軌件完成兩份意見才進人工核保](figures/b04-join.svg)

**圖 B-4　只看一般人工件和雙軌件。** 用兩枚硬幣代表兩條執行路徑。遇到並行分叉，在醫務和財務各放一枚。財務先完成，把一枚放在匯合點，此時不能往右走。醫務也到，收回一枚，剩下一枚才能走向人工核保。

接著只拿一枚硬幣走一般人工件。你會發現它從上方繞過兩個加號。如果把它接到右邊的加號，雙軌件會一直等著第三條分支，一般件也會等著另外兩條分支。反過來，若把右邊加號改成 X，兩個分支各抵達一次，可能建立兩份核保待辦。

事件型閘道也有一個常見錯用。「滿三天提醒後仍繼續等待」不適合直接建成「提醒或收到補件，誰先到就選誰」。提醒先到會讓另一個等待失效。圖 B-2 的非中斷邊界事件正好表達了兩者要共存。

### 同一張要保書，換三種閘道會怎樣？

先想一個問題。醫務和財務都符合送審條件，核保中心應該開一份工作，還是兩份？再想第二個問題。若只有醫務符合，還需不需要等財務？兩個問題一起問，才能分清三種閘道。

![圖 B-5，排他只挑第一個符合的分支，並行開兩條，包容開所有符合的分支](figures/b05-gateway-comparison.svg)

**圖 B-5　三種閘道的分流與匯合。** 此處用兩個獨立旗標 `needMed` 和 `needFin` 做比較。它是附錄的控制實驗。主流程的雙軌件則規定兩邊必做。

- **× 排他閘道（Exclusive，XOR）** 適合「挑一個主責單位」。若兩個條件都成立，Flowable 選 XML 中排在前面的那一條，本例先醫務。匯合時，每有一條抵達就往下走一次，不會等另一條。圖上方或下方的位置不決定優先順序。
- **＋ 並行閘道（Parallel，AND）** 適合「兩份意見都必須拿到」。即使旗標只勾醫務，仍會開出醫務和財務。這個成對模型中，醫務先交件時，不會出現核保待辦，要等財務交件。兩份任務可以同時存在，不保證使用兩條 Java 執行緒。
- **○ 包容閘道（Inclusive，OR）** 適合「有哪幾個需求，就送哪幾個單位」。只勾醫務就只開醫務，醫務完成就能核保。兩個都勾，就開兩份並等兩份。若模型有迴圈或交錯的路徑，匯合點要考慮還有哪些執行路徑能抵達，不能只數圖上有幾條線。

下面是 [GatewayTest](code-examples/nb-workflow-demo/src/test/java/com/example/insurance/nb/GatewayTest.java) 實際送進 Flowable 8 的四組輸入。每個格子表示分流後**第一批出現的待辦**。為了處理兩個旗標皆否的情況，排他與包容模型都明訂預設路徑，直接交人工核保。

| 需要醫務 | 需要財務 | × 排他 | ＋ 並行 | ○ 包容 |
|---|---|---|---|---|
| 否 | 否 | 人工核保 | 醫務、財務 | 人工核保 |
| 是 | 否 | 醫務 | 醫務、財務 | 醫務 |
| 否 | 是 | 財務 | 醫務、財務 | 財務 |
| 是 | 是 | **只有醫務** | 醫務、財務 | 醫務、財務 |

第一列的「人工核保」是我們設定的預設路線，沒有這條線時，所有條件都為假可能導致例外。最後一列的「只有醫務」則刻意暴露條件重疊的結果。若需求規定兩份都要，不能靠調整排他出口的前後順序來達成。

**匯合接錯的反例。** 測試模型 `labWrong` 用加號分流，卻用 X 匯合。醫務一完成，就同時看到「財務」和「人工核保」。等財務也完成，清單裡竟有**兩份人工核保**。排他匯合沒有等待功能，兩條路各自經過一次，就各建立一份任務。另一種錯法是用包容分流配上並行匯合。若只開醫務，並行匯合仍會等根本沒開的財務分支。

```bash
./gradlew test --tests '*GatewayTest'
```

可並排閱讀 [四個測試模型](code-examples/nb-workflow-demo/src/test/resources/processes/gateway-lab.bpmn20.xml)。前三個是 `exclusiveGateway`、`parallelGateway`、`inclusiveGateway` 的成對範例，第四個是故意接錯的反例。前三個各跑四種旗標組合，另加反例共 13 個測試。這些模型只隨測試載入。參考 [Flowable 的三種閘道執行語意](https://www.flowable.com/open-source/docs/bpmn/ch07b-BPMN-Constructs)。

## B.6 子流程、重複與多人會簽

| 建模需求 | 可選構件 | 需要事先決定的事 |
|---|---|---|
| 把照會的發出、提醒、收件包成一組 | 內嵌子流程 `subProcess`，收合時下方有加號 | 邊界計時器附在整組還是只附在收件任務？ |
| 不同商品共用同一份體檢流程 | 呼叫活動 `callActivity`，粗框 | 呼叫哪一版？哪些變數輸入、哪些結果傳回？ |
| 每份醫療文件各建立一份審查 | 多實例 `multiInstanceLoopCharacteristics` | 三條豎線代表並行，三條橫線代表循序。集合何時確定？ |
| 可能反覆要求不同資料 | 明確的回程連線或迴圈 | 何時結束？如何區分輪次？前一輪資料何時失效？ |
| 在整段受理期間處理撤回通知 | 事件子流程 `subProcess triggeredByEvent="true"` | 哪些狀態可以撤回？要中斷主線嗎？已出單如何處理？ |

固定兩個部門、兩種不同工作，圖 B-4 最清楚。若改成由資料決定有幾位專科醫師，逐一畫出十個分支就會失去彈性。這時可用一個多實例任務，逐筆處理名單。別讓所有人競寫同一個 `opinion`。每筆意見要能對應到審查者、文件版本與輪次，再依核決規則彙總。

若設計「達到兩票即可結束」，先驗證是否允許剩餘任務被取消。假設兩個同意已抵達，第三位恰好是唯一有否決權的人，單看票數就可能提前結束。這是業務條件不完整，即使 XML 合法也會出錯。

## B.7 從圖回到可執行 XML

打開 [第一張流程圖的原始檔](code-examples/nb-workflow-demo/src/main/resources/processes/simple-nb-underwriting.bpmn20.xml)。建議依以下順序閱讀。

1. `definitions` 的命名空間用來區分 BPMN 模型、圖形資訊與 Flowable 擴充。`targetNamespace` 用來識別模型命名空間，不需要連線到該網址。
2. `process id="simpleNbUnderwriting"` 表示定義鍵。`name` 是顯示名稱。修改顯示名稱與改變流程鍵的後果不同。
3. 找 `userTask id="uwReviewTask"`，再找以它為 `targetRef` 和 `sourceRef` 的兩條順序流。前者指向這份工作，後者從這裡出發。
4. 到 `bpmndi:BPMNPlane` 下找 `bpmnElement="uwReviewTask"`。圖形的 ID 和活動的 ID 是不同的，兩者靠 `bpmnElement` 對應。
5. 看 `dc:Bounds` 取得位置與尺寸，看 `di:waypoint` 取得線段轉折。單純移動方框不會改變核保規則。

```xml
<bpmndi:BPMNShape id="s2" bpmnElement="uwReviewTask">
    <dc:Bounds x="210" y="110" width="130" height="80"/>
</bpmndi:BPMNShape>
<bpmndi:BPMNEdge id="e1" bpmnElement="flow1">
    <di:waypoint x="136" y="150"/><di:waypoint x="210" y="150"/>
</bpmndi:BPMNEdge>
```

這一層稱為 **BPMN Diagram Interchange（BPMN DI）**。本書的 [QuickStartTest](code-examples/nb-workflow-demo/src/test/java/com/example/insurance/nb/QuickStartTest.java) 除了執行流程，也從部署後模型讀回人工任務寬度 130 和第一條連線的兩個座標點。主流程與收件模型只有執行語意，若匯入不會自動排版的建模工具，可能需要另外安排圖形。

### BPMN 標準和 Flowable 擴充的分界

`userTask`、`boundaryEvent`、`sequenceFlow`、`errorEventDefinition` 都是 BPMN 模型元素。`flowable:assignee`、`flowable:candidateGroups`、`flowable:delegateExpression`、`flowable:async` 是引擎擴充。`${issueDelegate}` 如何找到 Spring Bean，也取決於執行環境。能交換圖形，不表示換一套引擎就能直接執行。各元素的實作範圍請對照 [Flowable BPMN Constructs](https://www.flowable.com/open-source/docs/bpmn/ch07b-BPMN-Constructs)。

## B.8 用三個反例做模型審查

| 要求 | 刻意破壞哪個地方 | 應由哪個測試抓到 |
|---|---|---|
| 未知決定不得出單 | 把 `unknownDecision` 的 `targetRef` 從 `hold` 改為 `issue` | `unknownCodeCannotIssueEvenIfCallerBypassesService` 應找不到 `hold` |
| 提醒不得取消收件 | 將 `day3` 的 `cancelActivity` 改成 `true` | `remindThenDayFour` 應找不到原來的任務 B |
| 雙軌件核准後不得略過主管覆核 | 讓雙軌核准略過 `chief` | `parallelJoinAndCountersign` 應找不到主管待辦 |

請在練習副本中一次只改一處，先寫下預測，再執行測試。若變更後連部署都失敗，記錄是哪一條模型驗證規則阻擋。若能部署但測試失敗，說明業務規格需要額外的斷言保護。若測試仍全部成功，就要回頭檢查測試是否真的經過改動的路徑。

---

<a id="appendix-c"></a>

# 附錄 C　DMN 決策建模與核保分流

商品人員問核保主管「如果把雙軌會審的門檻從兩千萬元調到兩千五百萬元，哪些案件會改送別的單位？原本五百萬元以下的案件會受到影響嗎？」

打開第 3 章的 Java 程式就能找出門檻。但要讓商品人員、核保主管與工程師一起確認改動的範圍，最好能把**輸入、判斷條件、輸出與臨界值**放在同一張表上。這正是本附錄要做的事。

我們會把第 1 章的四條規則寫成可部署的決策表，用 **Flowable 8.0.0 DMN 引擎**執行，逐筆比對原本的 Java 函式，最後故意把一個小於號改錯，看看引擎如何回應。以下數字都是教學假設。

## C.1 把一個流程問題改寫成決策問題

DMN 的全名是 Decision Model and Notation，中文可譯為「決策模型與標記法」。建模時，先把問題縮小到一個可以明確作答的範圍。

| 訪談時聽到的問題 | 適合放在哪裡 | 原因 |
|---|---|---|
| 這張要保書需要哪一種審查？ | 本附錄的 DMN 決策表 | 給定資料與規則版本，就能求出結果 |
| 醫務與財務誰先完成？要等兩邊嗎？ | 第 3 章的 BPMN | 需要記住哪些工作已完成，以及誰仍在等待 |
| 財務人員收到新證明後，還要安排哪些調查？ | 附錄 D 的 CMMN 個案 | 要隨新增的證據與專業判斷調整工作 |
| 公司最後是否接受這件投保申請？ | 另訂完整核決規格 | 這張分流表沒有足夠資料，也沒有核決權限 |

本例只回答第一題。決策鍵叫 `nbRouting`。主要輸出 `route` 決定由哪一條路繼續，第二個輸出 `reason` 讓查核人員知道原因。同樣回傳 `MANUAL` 的兩張要保書，一張可能是告知內容需要檢視，另一張可能只因為保額超出自動處理範圍。

## C.2 怎麼讀決策需求圖？

決策需求圖（Decision Requirements Diagram，DRD）用來表達「為了回答這個問題，還需要什麼資訊」。先從方框中的問題往回看，再沿著箭頭確認資料提供給哪個決策。

![圖 C-1，保額與告知旗標提供給審查方式決策，兩千萬元的試算得到雙軌會審](figures/c01-requirements.svg)

**圖 C-1　左側是決策需求圖，右側是一次試算。** 左側的兩個圓端方框代表輸入資料，直角方框代表決策。兩條箭頭都指向同一個決策，沒有規定要先讀保額還是先讀告知。右側的結果也不會自行建立人工待辦。

遇到較大的決策模型，還會看到以下幾種元素。

| 元素 | 用途 | 如果商品規格擴充，可以如何使用 |
|---|---|---|
| Input Data，輸入資料 | 提供已知事實 | 本次申請保額、既有有效保額 |
| Decision，決策 | 依輸入與邏輯產生結果 | 先算「累計保額」，再決定「核決層級」 |
| Business Knowledge Model，業務知識模型 | 表達可重複呼叫的計算邏輯 | 不同商品共用的保額折算函式 |
| Knowledge Source，知識來源 | 指明規則或判斷的依據 | 經核准的商品核保手冊與適用版次 |

後兩項在這個小型模型中沒有使用。假設需求改成「看累計保額」，原先的兩個輸入就不夠。某人這次申請 400 萬元，另有 1,700 萬元有效保額。假設告知旗標為 `false`，而新規格按兩者合計的 2,100 萬元分流，結果就會從 `STP` 變成 `DUAL`。只改門檻數字，無法補回原本缺少的資訊。

## C.3 逐列讀完一張可執行的決策表

先約定輸入格式。`amount` 是新臺幣整數元，必須大於零。`disclosureFlag` 是布林值，`true` 代表告知內容需人工檢視。外部若沒有提供旗標，就在求值前拒絕這次輸入。用 `false` 補空值，會讓部分資料不全的低保額案件誤走直通路徑。

這張表使用 **Unique（U）** 命中原則。每一列的輸入條件必須全部成立，該列才算命中。表中的「不限」表示這一列不再依該欄區分，進件時仍必須提供有效的布林值。

| U | 保額條件（元） | 告知旗標 | `route` | `reason` |
|---|---|---|---|---|
| R1 | 0 < 保額 ≤ 5,000,000 | `false` | `STP` | `LOW_CLEAR` |
| R2 | 0 < 保額 ≤ 5,000,000 | `true` | `MANUAL` | `DISCLOSURE` |
| R3 | 5,000,000 < 保額 < 20,000,000 | 不限 | `MANUAL` | `MID_RANGE` |
| R4 | 保額 ≥ 20,000,000 | 不限 | `DUAL` | `HIGH_AMOUNT` |

拿第 8 章的 `NB-800` 試算。保額 20,000,000 元，告知旗標為 `true`。

1. R1、R2 都要求保額不超過五百萬元，兩列都排除。
2. R3 的上限是嚴格小於兩千萬元，剛好兩千萬元也排除。
3. R4 包含等號，命中。結果是 `DUAL`，原因為 `HIGH_AMOUNT`。

再用五百萬元、旗標為 `true` 試算，命中的會是 R2。保額增加一元就改命中 R3，審查方式仍是 `MANUAL`，原因卻不同。**若測試只核對審查方式，便會漏掉這個差異。**

## C.4 多列命中時該怎麼辦？

命中原則（hit policy）決定多條規則同時成立時如何解讀結果。先問業務人員「重疊是否合理」，再選原則。

| 原則 | 規則重疊時的語意 | 適用情境或限制 |
|---|---|---|
| Unique，U | 最多一列命中，多列即違反規則 | 審查方式必須互斥。還要另外測試沒有任何一列命中的缺口 |
| Any，A | 可以命中多列，但各輸出欄位都必須一致 | 若審查方式相同、原因碼不同，仍無法用 Any 消除差異 |
| First，F | 取表中第一列符合者 | 例外規則優先，換列次序可能改變業務結果 |
| Priority，P | 依預先定義的輸出優先順序取值 | 例如照風險分級的優先順序選一級，不靠列次序決定 |
| Rule Order，R | 收集多個結果，依規則列次序排列 | 人員需要依手冊順序逐項說明命中原因 |
| Output Order，O | 收集多個結果，依輸出優先順序排列 | 顯示所有警示，並優先列出嚴重項目 |
| Collect，C | 收集命中的結果，基本形式不承諾順序 | 例如列出待補文件。應另約定去重和顯示順序 |

想像兩條規則分別是「缺收入證明就要求補收入證明」及「缺財務問卷就要求補財務問卷」。兩項都缺時，採 First 只會取得第一項，往往要再照會一次。此時可將「需要哪些文件」獨立為另一張多結果決策表，保留原來只有一個審查方式的表。

這也會改變程式介面。讀單一列時可以取一個欄位集合，多結果則必須接受多列，並確認零列代表「無缺件」還是「資料不足」。不要從多列結果直接拿第一筆。本附錄實測 Unique，其餘原則用來比較設計選項。各原則與嚴格模式可查閱 [Flowable 決策表指南](https://www.flowable.com/open-source/docs/dmn/ch06-DMN-Introduction)。

## C.5 對照 XML，找出保額的那個等號

開啟 [routing.dmn.xml](code-examples/nb-workflow-demo/src/test/resources/appendices/routing.dmn.xml)。先找 `decision id="nbRouting"`，再看 `decisionTable hitPolicy="UNIQUE"`。前兩個輸入欄位依序是 `amount` 與 `disclosureFlag`，兩個輸出依序為 `route` 與 `reason`。以下是 R3 和 R4 的實際內容。

```xml
<rule id="R3">
  <inputEntry id="a3"><text><![CDATA[${amount > 5000000 && amount < 20000000}]]></text></inputEntry>
  <inputEntry id="b3"><text></text></inputEntry>
  <outputEntry id="c3"><text>"MANUAL"</text></outputEntry>
  <outputEntry id="d3"><text>"MID_RANGE"</text></outputEntry>
</rule>
<rule id="R4">
  <inputEntry id="a4"><text>&gt;= 20000000</text></inputEntry>
  <inputEntry id="b4"><text></text></inputEntry>
  <outputEntry id="c4"><text>"DUAL"</text></outputEntry>
  <outputEntry id="d4"><text>"HIGH_AMOUNT"</text></outputEntry>
</rule>
```

R3 使用完整運算式，`CDATA` 讓 XML 解析器保留小於號和邏輯運算子。R4 的 `&gt;=` 解碼為 `>=`，套用在第一欄的輸入變數。第二欄保留空的輸入格，表示這兩列對旗標不另設條件。輸出字串保留雙引號，避免被當成變數名稱。

**可攜性要分兩層看。** [OMG 的 DMN 規格](https://www.omg.org/spec/DMN/1.6/) 定義了 FEEL（Friendly Enough Expression Language）等語意。本例 XML 採用 `20191111/MODEL/` 命名空間，條件使用這套 Flowable 8 引擎可執行的 EL 寫法。`${...}` 不能直接當作標準 FEEL 交給另一套引擎。移轉前要分別驗證模型格式、運算式與資料型別，再跑相同的邊界案例。

## C.6 從 Java 執行並檢查結果

[完整測試 DmnRoutingTest](code-examples/nb-workflow-demo/src/test/java/com/example/insurance/nb/DmnRoutingTest.java) 用獨立的 H2 資料庫 `nb_dmn`，測試開始時建立引擎、開啟嚴格模式並部署資源，測試結束後關閉引擎。這是獨立的規則實驗，不會建立要保書或出單工作。

```java
var config = DmnEngineConfiguration.createStandaloneInMemDmnEngineConfiguration();
config.setJdbcUrl("jdbc:h2:mem:nb_dmn");
config.setDatabaseSchemaUpdate("true");
config.setStrictMode(true);
engine = config.buildDmnEngine();
engine.getDmnRepositoryService().createDeployment().addClasspathResource(RULES).deploy();
```

接著把兩個變數交給決策服務。`key` 是決策 ID，不能把檔案名稱或表格內的 `routeTable` 誤傳進來。

```java
return engine.getDmnDecisionService().createExecuteDecisionBuilder()
        .decisionKey(key).variable("amount", amount).variable("disclosureFlag", flag)
        .executeDecisionWithAuditTrail();
```

這個方法回傳本次求值的檢查資料。先讀 `isFailed()`，再檢查 `getDecisionResult()` 恰好一列，才取出 `route` 與 `reason`。追查規則重疊時，可以從 `getRuleExecutions()` 看各列是否成立。若要在正式系統保存依據，還應記錄決策鍵、模型版本、部署識別碼、受控輸入版本及決策時間。測試裡的回傳物件不會替你制定保存政策。

## C.7 三種錯誤，要用三種方法驗證

在 [範例專案](code-examples/nb-workflow-demo/) 根目錄執行。

```bash
./gradlew test --tests '*DmnRoutingTest'
```

| 故障 | 怎麼重現 | 測試觀察 |
|---|---|---|
| 資料不完整 | 告知旗標缺值、保額為零或負數 | 測試輔助方法 `DmnRoutingTest.route` 在呼叫引擎前拒絕，避免把未知當成否 |
| 沒有命中 | 刻意繞過輸入檢查，直接用 0 元求值 | 結果清單為空。Unique 無法保證每個輸入都有答案 |
| 規則重疊 | 在另一個決策鍵 `overlapLab` 中，把 R3 的上限改為含等號 | 兩千萬元同時符合兩列，嚴格模式下 `isFailed()` 為真 |

另有九組有效輸入。每組都先檢查 DMN 輸出的路由和原因碼是否各自符合預期，再把路由與第 3 章 `NewBusinessWorkflow.route` 的回傳值比對。原 Java 函式只回傳路由，沒有原因碼。合計 **12 個測試案例**。重疊的模型只存在測試資料庫，書中原始決策表保持正確。

### 回答開頭的改版問題

如果把門檻調到兩千五百萬元，R3 的上限與 R4 的下限必須同步修改。以本表其他條件不變為前提，原保額介於 **20,000,000 至 24,999,999 元** 的案件會從 `DUAL` 改為 `MANUAL`。五百萬元以下的兩列不受影響。若沿用工作台一千萬元的核決上限，這批改走 `MANUAL` 的案件仍須送主管覆核。若只把 R4 調高，缺口內的案件會變成零列命中。

建議把 19,999,999、20,000,000、24,999,999、25,000,000 四筆分別交給新舊表，兩種告知旗標都測一次。這是延伸練習，隨書測試採用原兩千萬元門檻。如果也要調整隨書專案，須同步檢查 Java 分流函式、工作台提示與兩套微服務的 `CheckApproval`。否則新決策表可能送出 `MANUAL`，核保服務卻仍按兩千萬元門檻回覆 `DENIED`。正式切換時，先確認哪些案件採用新規則，以及既有案件補件後要沿用原版還是重新判定。單用決策鍵選取目前的規則，無法說明舊案當時適用哪一版。

## C.8 決策完成後，工作由誰接手？

如果未來要把這張表接到第 3 章，可以在受理服務求出 `route` 後，保存決策證據，再把經驗證的結果交給原 BPMN 閘道。`DUAL` 只表示需要雙軌會審。之後如果財務人員指出資料有疑義，應另行追蹤調查工作。下一篇附錄就從這一刻開始。

---

<a id="appendix-d"></a>

# 附錄 D　CMMN 個案管理與財務特案調查

承接附錄 C 的 `NB-800`。兩千萬元的要保書要送雙軌會審，財務人員發現申請書上的收入與證明文件有落差。保戶補交一份文件，接下來會發生什麼事？

**情境 A**　補交的是完整年度資料，原本的落差已能合理說明。財務人員可以直接整理意見。

**情境 B**　補交後仍有疑義。作業人員安排訪談，另一位專家檢視財務資料。訪談可能先結束，專家也可能先交報告。兩份資料都到齊才足以提出意見。

兩次調查有相同的目標，實際做的工作卻不同。本附錄用 **Flowable 8.0.0 CMMN 引擎**執行同一份個案計畫，觀察工作何時出現、證據何時備齊。另外還要解開一個很容易誤判的情況。為什麼明明已經沒有待辦，個案仍然開著？

## D.1 什麼情況值得引進個案管理？

CMMN 是 Case Management Model and Notation，中文可譯為「個案管理模型與標記法」。典型建模方式是先列出本案有哪些工作、證據、限制與目標，再寫出每一項工作的啟動及結束條件。工作是否出現，可能取決於個案資料、其他工作已發生的事件，或人員的判斷。

拿「要不要訪談」當例子，就能區分三種模型。

| 模型 | 會問的問題 | 可以表達的內容 |
|---|---|---|
| DMN | 依這批資料，是否需要追加調查？ | 一次求值產生建議結果，以及原因碼 |
| CMMN | 這個特案有哪些調查可以開始？哪些證據仍缺？ | 個案存續期間的工作、啟動條件、里程碑及結案狀態 |
| BPMN | 財務意見交回之後，新契約主流程往哪裡走？ | 由核保員審查，符合指定條件再交主管 |

如果實際需求永遠只有兩個分支，用 BPMN 排他閘道搭配並行閘道也能做完。本例刻意縮小，讓你能看清楚執行機制。當調查項目愈來愈多，工作可能因後續資料而新增、取消、重做，且有些要由受授權人員決定啟動時，才更值得比較 CMMN 與原有方案的維護成本。

## D.2 從一份個案計畫讀出兩種處理結果

![圖 D-1，同一份財務特案計畫，補件足夠時可直接提出意見，仍有疑義時則需要兩項調查](figures/d01-case-paths.svg)

**圖 D-1　兩個個案的執行紀錄對照。** 左欄列出觀察時點。沿著同一列橫向比較，就能看出兩件申請各自啟動了哪些工作。

先看第三列。情境 A 從未建立「訪談」與「專家審查」這兩份人工待辦。兩項工作仍然寫在同一份模型裡，但啟動條件沒有成立。再看倒數第二列。兩邊都已達成「證據已備齊」的里程碑，仍有一份「提交財務意見」要做。**證據備齊、財務意見交回、核保核准，是三個不同的事實。**

## D.3 讀懂 XML 的三種 ID

打開 [finance.cmmn.xml](code-examples/nb-workflow-demo/src/test/resources/appendices/finance.cmmn.xml)，往下找 `piInterview`。你會發現「訪談」出現在好幾個地方。

```xml
<planItem id="piInterview" definitionRef="interview">
  <entryCriterion id="startInterview" sentryRef="needMore"/>
</planItem>
```

```xml
<humanTask id="interview" name="訪談"/>
```

`interview` 定義工作本身，`piInterview` 則把這項工作放進財務特案計畫。`startInterview` 是進入條件的 ID，指向 `needMore` 這組啟動條件。引擎建立訪談待辦時，還會產生執行期的任務 ID。這與第 1 章的任務 A、任務 C 共享同一個核保節點，卻有不同的任務 ID，是相近的觀念。

| 名稱 | 本例識別碼 | 用途 |
|---|---|---|
| Case Definition，個案定義 | `financeCase` | 這一類財務特案的模型鍵 |
| Case Plan Model，個案計畫 | `financePlan` | 最外層工作範圍，包含完成規則 |
| Plan Item Definition，計畫項目定義 | `interview` | 定義一項工作及其類型，例如 `humanTask` |
| Plan Item，計畫項目 | `piInterview` | 引用工作定義，設定在這個計畫裡的啟動條件 |
| Sentry，條件組 | `needMore` | 指定應觀察哪些事件與資料條件 |
| Case Instance，個案實例 | `open` 回傳的 `id` | 每開一件特案，引擎就產生一個實例 ID |
| Business Key，業務鍵 | `NB-800-F1` 等 | 讓業務系統找到這一次調查 |
| Task ID，任務 ID | `task.getId()` | 完成這次訪談所用的識別碼 |

如果調查再分為「資料蒐集」與「專業判讀」，可以用 Stage 將相關工作分成階段，各自設定啟動及完成條件。本例只有最外層的個案計畫，沒有多加巢狀階段。文件影像也不放在個案變數中。完整證明應由具備存取控制的文件系統保管，個案只保存必要參照與判斷結果。

## D.4 Sentry 怎麼決定啟動哪些工作？

從最容易看錯的一個例子開始。財務人員把評估結果選為 `INVESTIGATE`，畫面還沒有送出，訪談要立刻出現嗎？本例要求**完成核對任務，而且提交的結果是需要調查**，才啟動訪談與專家審查。

```xml
<sentry id="needMore">
  <planItemOnPart id="checkedGap" sourceRef="piCheck">
    <standardEvent>complete</standardEvent>
  </planItemOnPart>
  <ifPart><condition>${assessment == 'INVESTIGATE'}</condition></ifPart>
</sentry>
```

- **On Part** 觀察事件。`sourceRef="piCheck"` 指向計畫項目，`complete` 表示該項目已完成。把 `sourceRef` 寫成工作定義 `check`，引用的層次就錯了。
- **If Part** 檢查資料。本例檢查 `assessment`，初值為 `PENDING`，完成核對時一起寫入 `CLEAR` 或 `INVESTIGATE`。
- **Entry Criterion** 把這組條件接到工作上。`piInterview` 和 `piExpert` 各有一個進入條件，都引用 `needMore`，所以一旦成立，兩份工作都會出現。

與進入條件相對的是 Exit Criterion，可以用事件與資料條件結束某個仍在進行的範圍。例如整件申請撤回時，可能需要停止尚未結束的調查。本例的撤回測試直接呼叫終止個案 API，沒有另外部署撤回事件或離開條件。

### 同一組裡的「且」，不同組之間的「或」

![圖 D-2，核對完成且已釐清，或訪談與專家審查都完成，任一組成立即可達成里程碑](figures/d02-sentries.svg)

**圖 D-2　達成里程碑的邏輯示意。** 這張圖用文字呈現條件關係，線條不代表 BPMN 順序流。

里程碑 `piReady` 掛了兩個進入條件。它們分別參考 `alreadyClear` 與 `bothDone`。

```xml
<planItem id="piReady" definitionRef="ready">
  <entryCriterion id="directReady" sentryRef="alreadyClear"/>
  <entryCriterion id="investigatedReady" sentryRef="bothDone"/>
</planItem>
```

條件組 A 要求「核對完成」且評估為 `CLEAR`。條件組 B 則要訪談與專家審查都完成。任一組滿足，就能達成這個里程碑。

```xml
<sentry id="bothDone">
  <planItemOnPart id="interviewDone" sourceRef="piInterview">
    <standardEvent>complete</standardEvent>
  </planItemOnPart>
  <planItemOnPart id="expertDone" sourceRef="piExpert">
    <standardEvent>complete</standardEvent>
  </planItemOnPart>
</sentry>
```

若保留 `directReady`，再把 `bothDone` 拆成兩個 Sentry，讓訪談與專家審查各自對應一個進入條件，就把「兩份都要」改成「任一份即可」。模型可能仍能部署，卻會提早要求財務人員交出意見。測試真正要抓的就是這個差異。

Flowable 的一般 Sentry 評估可以記住先前已滿足的事件部分，因此先完成訪談、稍後交回專家報告也能滿足這一組條件。若規格要求只在指定事件當下判斷，須額外核對觸發模式，不能假設稍後修改變數永遠無影響。參考 [Flowable CMMN 指南的 Sentry evaluation](https://www.flowable.com/open-source/docs/cmmn/ch06-cmmn)。

## D.5 里程碑達成，為什麼還有工作？

里程碑（Milestone）記錄有意義的進展。本例在 `piReady` 達成後，由 `readyReached` 觀察 `occur` 事件，開出最後一份「提交財務意見」的人工任務。這裡用 `occur`，對應里程碑的發生。前面兩份人工調查觀察的則是 `complete`。

| 觀察位置 | 正常情況 |
|---|---|
| `INVESTIGATE` 已提交 | 訪談和專家審查各一份，已達成里程碑數為 0 |
| 先完成任何一份 | 只剩另一份調查，已達成里程碑數仍為 0 |
| 另一份也完成 | 已達成里程碑數為 1，新待辦只有「提交財務意見」 |
| 財務意見提交 | 個案正常完成，歷史中仍查得到一次里程碑 |

最後一步的範例意見為 `REFER_TO_UW`，意指交回核保人員判斷。它沒有直接代表核准、拒保或出單。

## D.6 待辦清空了，個案怎麼還開著？

把模型複製一份，將 `autoComplete` 改為 `false`。在這份對照模型中選擇 `CLEAR`，再提交財務意見，人工待辦數會降為 0，但查詢執行中的個案仍會得到 1 筆。為什麼會和圖 D-1 的結果不同？

要查原因，先分清楚工作定義、計畫項目實例及人工待辦。引擎裡的計畫項目有自己的生命週期。以下挑出讀案例最常碰到的幾個狀態，並非完整的狀態轉移表。

| 狀態 | 意義 | 是否已經有本例的人工待辦？ |
|---|---|---|
| `available` | 已列入計畫，等待進入條件 | 尚未建立 |
| `enabled` | 若使用手動啟動規則，已具備啟動資格，等待人員啟動 | 此模型沒有開啟手動啟動 |
| `active` | 工作正在執行 | 本例的人工任務此時可查到 |
| `completed` | 此項工作已正常完成 | 不再列為待辦 |
| `terminated` | 在尚未正常完成前被終止 | 不應當成已交付的調查成果 |

在直接釐清的案例中，`piInterview` 和 `piExpert` 沒有啟動，卻仍是 `available`。在 `autoComplete="false"` 的對照模型裡，這兩個尚可啟動的項目會阻止自動結案。要找出原因，得查計畫項目實例，光看人工待辦清單看不出來。

實驗使用的主要模型做了兩個設定。

```xml
<casePlanModel id="financePlan" autoComplete="true" name="財務特案">
```

```xml
<planItem id="piReport" definitionRef="report">
  <itemControl>
    <requiredRule><condition>${true}</condition></requiredRule>
  </itemControl>
  <entryCriterion id="startReport" sentryRef="readyReached"/>
</planItem>
```

第一個設定允許未啟動的選用項目不再擋住自動結案。第二個設定明定財務意見是必要項目。在本例的正常路徑中，財務人員提交意見後，必要工作已完成，也沒有其他工作仍在進行，引擎便會自動結案。若業務還要求確認意見內容、簽署人與文件版本，必須在提交時另行驗證，光靠 `requiredRule` 無法證明內容正確。

## D.7 用 Flowable 8 重現兩種結案方式

[完整測試 CmmnFinanceTest](code-examples/nb-workflow-demo/src/test/java/com/example/insurance/nb/CmmnFinanceTest.java) 使用獨立的 H2 資料庫 `nb_cmmn`。開案時，指定個案定義鍵、業務鍵與初始變數。

```java
var c = engine.getCmmnRuntimeService().createCaseInstanceBuilder()
        .caseDefinitionKey("financeCase").businessKey(ref)
        .variable("assessment", "PENDING").start();
```

查人工待辦用 `getCmmnTaskService()`。要查 D.6 節提到的兩個選用項目，則改用個案執行服務查計畫項目實例。以下節錄自反例測試。

```java
var available = runtime.createPlanItemInstanceQuery().caseInstanceId(id)
        .planItemInstanceStateAvailable().list().stream().map(i -> i.getElementId()).sorted().toList();
assertEquals(List.of("piExpert", "piInterview"), available);
```

從 [範例專案](code-examples/nb-workflow-demo/) 根目錄執行以下命令。

```bash
./gradlew test --tests '*CmmnFinanceTest'
```

| 測試情境 | 驗證重點 |
|---|---|
| 補件足以釐清 | 直接達成里程碑，只有提交意見待辦，完成後查到 `completed` |
| 訪談先完成 | 仍等專家，不能提早達成里程碑 |
| 專家先完成 | 仍等訪談，順序不改變結果 |
| 輸入未知評估碼 | 測試的 `assess` 方法先拒絕，保留同一件案子的核對工作 |
| 關閉自動結案 | 測試另部署 `manualCloseLab`，驗證零待辦、兩個可用項目、一件仍開啟的個案，最後手動完成 |
| 訪談後申請撤回 | 終止個案，歷史狀態為 `terminated`，未取得完整證據，不產生里程碑 |

共 **6 個測試案例**。想觀察最容易忽略的狀況，可單跑 `./gradlew test --tests '*CmmnFinanceTest.optionalItemsCanKeepAnEmptyCaseOpen'`。在 `runtime.completeCaseInstance(id)` 前設中斷點，分別查工作、計畫項目與個案，再執行最後一步比較結果。這個手動完成命令只用來驗證對照組，不能用來批次清除原因不明的在途特案。

## D.8 要把特案交回新契約主流程，雙方要約定什麼？

本書的個案實驗與 BPMN 主流程分開執行。實際整合時，建議先畫出資料交接表，再決定由哪個服務負責啟動與回覆。

| 交接時點 | 建議攜帶的資料 | 需要避免的錯誤 |
|---|---|---|
| 主流程發起調查 | 要保書號、主流程實例 ID、調查輪次、文件版本、請求識別碼 | 單用要保書號，讓兩輪調查混在一起 |
| 特案受理 | 對應的個案實例 ID、個案定義版本 | 網路逾時後重開第二個相同特案 |
| 特案交回意見 | 原請求識別碼、意見代碼、證據版本、簽署依據與事件 ID | 只收到「完成」兩字就當作核保通過 |
| 主流程收到結果 | 檢查是否仍在等這一輪，保存去重紀錄與處理結果 | 舊輪回覆誤推進新一輪等待 |
| 任一方撤回或改版 | 撤回原因、已完成項目、仍需保存的證據 | 用終止掩蓋已有成果，或讓另一端無限等待 |

若個案完成時主流程還沒建立訂閱，第 7 章的收件匣（Inbox）做法就派上用場。先保存回覆，再依請求識別碼嘗試交付。若收到的只是調查終止通知，就應轉入核對撤回原因的路徑，不能沿用正常交回意見的路徑。

### 最後一題

如果訪談已完成，專家還沒回覆，客戶卻又補交新版收入證明，能不能直接把 `assessment` 改回 `CLEAR`？先確認先前訪談、進行中的專家意見究竟依據哪一版證明，誰可以取消已開始的調查，以及哪些成果仍須保留。若這些問題沒有答案，直接改一個變數，很可能同時留下舊工作與新的結案條件。

隨書實驗刻意限制每輪只評估一次。若要支援多輪調查，可以為新資料建立另一個有版本的調查範圍，明確結束舊範圍，再讓新一輪條件各自評估。讀者可對照 [OMG CMMN 1.1 規格](https://www.omg.org/spec/CMMN/1.1/) 與 [Flowable 對計畫項目、必要規則及自動結案的說明](https://www.flowable.com/open-source/docs/cmmn/ch06-cmmn)，分辨標準元素與引擎行為。

---

<a id="appendix-e"></a>

# 附錄 E　Flowable 8 與 Keycloak 身分驗證及權限控管實戰

Ben 是核保員，也兼任主管。他以核保員身分核准一件兩千萬元的要保書。下一站正好要找主管。Keycloak 回答「Ben 有主管角色」，Flowable 也確實建立了主管任務。為什麼工作台要拒絕他？

因為公司問的其實是「**Ben 有沒有資格覆核這一件？**」登入系統知道他是誰，流程引擎知道目前等哪一站，業務系統才有這件要保書的簽核紀錄。本附錄用同一套程式把三份資訊接起來，最後透過測試送出一個應該被拒絕的請求。

- 想先操作，讀 E.1、E.4 至 E.6，再走[第 8 章](#chapter8)的多人演練。
- 想理解程式，先看 E.2、E.3 和 E.7 至 E.12。開著 [CaseDesk.java](code-examples/nb-workflow-demo/src/main/java/com/example/insurance/nb/security/CaseDesk.java) 對照每一項判斷。
- 已經有公司登入平台，先比較 E.5 的權杖設定與 E.8 的驗證條件，再看 E.13 至 E.15 的服務帳號、測試及上線前檢查。

## E.1 先選身分來源，兩種模式用同一套流程

從書稿目錄進入 `code-examples/nb-workflow-demo`。這個專案只有一份主流程 XML、一份 `NewBusinessWorkflow` 和一份工作台業務服務。Spring Boot 以 Profile 決定載入哪個身分來源。第一次使用 `keycloak` 請先完成 E.4。以下兩個指令**一次選一個**。

```bash
./gradlew bootRun --args='--spring.profiles.active=demo'
```

```bash
./gradlew bootRun --args='--spring.profiles.active=keycloak'
```

| 要比較的地方 | `demo` | `keycloak` |
|---|---|---|
| 怎麼切換人員 | 模擬帳號選單或 `X-Demo-User` | 由 Keycloak 登入，換人先登出 |
| 後端相信什麼 | 僅供本機練習的固定名單 | BFF 的登入 Session 與後端已驗證的權杖 |
| 沒有身分 | 受保護的業務操作回 `401` | 沒有登入 Session，讀取 `/api/me` 回 `401` |
| 超過核決額度、跨區、自行覆核 | 依相同的業務條件拒絕 | 依相同的業務條件拒絕 |
| 文件平台怎麼送通知 | 模擬 `docs-service` | 使用 Client Credentials 取得服務權杖 |

只想驗證後端，可以先執行 `./gradlew test --tests '*ApiTest'`。測試會自行開啟隨機連接埠，不需要 Node.js、Docker 或已啟動的 Keycloak。要看網頁須先完成 E.4 的前端建置。

[第 8 章的 `walkthrough`](#chapter8) 保留為單次命令列示範，不開放 HTTP，也不能和上述兩種模式混用。無 Profile 時不開工作台。`keycloak` 不會因登入服務失聯就改信模擬帳號。[WebMode](code-examples/nb-workflow-demo/src/main/java/com/example/insurance/nb/security/WebMode.java) 會在啟動時拒絕混用，兩種網頁模式都要求綁定 `127.0.0.1`。參考 [Spring Boot Profiles](https://docs.spring.io/spring-boot/reference/features/profiles.html)。

> 模擬帳號沒有密碼驗證，任何能連上這個模式的人都可以扮演主管。勿將它用於共用測試站、對外轉送或正式環境。人員帳密與範例案件是公開的教學資料，兩個用戶端的機密由讀者在本機產生。

## E.2 瀏覽器、BFF 和 Keycloak 各自保管什麼？

Amy 第一次打開工作台，伺服器還不知道她是誰。她在 Keycloak 輸入帳密後回到工作台。此時她可以進件，卻不能替 Ben 核保。要理解這一連串變化，先把三個角色分開。

**Vue 3 工作台** 顯示表單與待辦。**BFF（Backend for Frontend）** 是專門服務這個前端的後端。在本書中，Spring Boot 同時提供 Vue 靜態檔、登入回呼與案件 API。**Keycloak** 維護身分、登入狀態、群組和角色，簽發權杖。只有 BFF 以 `nb-bff` 的身分向 Keycloak 交換及更新人員權杖。

| 名稱 | 本例解決的問題 | 對照程式 |
|---|---|---|
| OAuth 2.0 | 用戶端如何取得存取資源的授權？ | BFF 使用授權碼流程，文件平台另用 Client Credentials |
| OpenID Connect（OIDC） | 誰完成了這次登入？ | 以 `openid` 要求登入，在後端驗證 ID Token |
| JSON Web Token（JWT） | 這份聲明由誰簽發、給誰用、有沒有被改過？ | Spring Security 驗證簽章、發行者、受眾與時效 |
| Keycloak | 到哪裡登入、取得權杖與驗章公鑰？ | `nb` Realm 的授權、權杖及公鑰端點 |

第 1～9 章的 BFF 與 Flowable 在同一個 Spring Boot 程序。第 10 章以後，`python3 lab.py keycloak` 在 `workflow-service` 啟動 BFF。驗證通過後直接呼叫同一個 JVM 裡的 `CaseDesk`，因此不需要再啟動第五個服務，也不用把人員權杖從一個微服務轉傳到另一個微服務。

### 登入後，為什麼會有這麼多憑證？

| 名稱 | 放在哪裡 | 能做什麼 |
|---|---|---|
| 授權碼（code） | 短暫經由瀏覽器回到後端回呼網址 | BFF 搭配用戶端機密與 PKCE 驗證值交換權杖，不能拿來核保 |
| 身分權杖（ID token） | 後端 OIDC 登入資料 | BFF 確認登入者的 `sub`，不當作 API 存取憑證 |
| 存取權杖（Access token） | 後端 Session | 供後端驗證 `nb-api` 受眾及業務角色 |
| 更新權杖（Refresh token） | 後端 Session | 由 BFF 送往 Keycloak 更新權杖 |
| `NBSESSION` | 瀏覽器的 HttpOnly Cookie | 隨要求送回 Spring Boot，對應伺服器上的工作階段 |
| CSRF 防護值 | Vue 記憶體 | 搭配同一個 Session 的寫入要求，單獨使用沒有登入權限 |

要分清楚兩個登入狀態。Keycloak 有自己的單一登入（SSO）Cookie。工作台有自己的 `NBSESSION`，內容是工作階段識別碼。兩個站台各自管理狀態。即使工作台因閒置而結束 Session，若 Keycloak 登入仍有效，再走一次登入流程仍可能直接返回工作台。

OAuth 2.0 允許多種存取權杖格式。本例使用簽章 JWT。簽章能驗證來源和完整性，內容仍可讀取。請勿放入病歷、告知事項或保戶個資，也不要把權杖貼到公開解碼網站。可對照 [OIDC Core](https://openid.net/specs/openid-connect-core-1_0.html)、[JWT 規格](https://www.rfc-editor.org/rfc/rfc7519.html) 與 [Keycloak 的 OIDC 端點](https://www.keycloak.org/securing-apps/oidc-layers)。

## E.3 跟著 Amy 的第一筆進件走一次

![圖 E-1　瀏覽器傳遞授權碼，BFF 在後端交換、保管與更新權杖](figures/e02-oidc.svg)

1. **進入工作台**　Vue 讀取 `GET /mode`。若是 `keycloak`，再呼叫 `GET /api/csrf`。第一次沒有登入，收到 `401`，瀏覽器便前往 `/oauth2/authorization/keycloak`。
2. **啟動登入**　Spring Security 建立這次授權要求，保留 `state`、`nonce` 的驗證資料及 PKCE 的 `code_verifier`，經瀏覽器把 `code_challenge` 送往 Keycloak。Amy 的密碼只填在 Keycloak 的登入頁。
3. **接收回呼**　Keycloak 請瀏覽器把短效授權碼送回 `/login/oauth2/code/keycloak`。這個網址由 Spring Security 處理。`state` 將回呼與本次要求配對。BFF 使用機密用戶端身分、授權碼和 `code_verifier` 呼叫權杖端點。Keycloak 依 S256 核對先前收到的摘要。
4. **建立登入狀態**　後端驗證 ID token 的簽章、發行者、受眾和 `nonce` 等資訊，更新 Session ID，把登入身分和授權資料留在伺服器。瀏覽器回到乾淨的首頁，Vue 取得 CSRF 防護值，再以 `GET /api/me` 讀取顯示所需欄位。
5. **送出要保書**　Amy 按下「啟動流程」。瀏覽器帶上 Session Cookie，Vue 加入 `X-CSRF-TOKEN`。後端取出並驗證這次登入的存取權杖，核對 `submit` 與業務條件，才建立流程並回傳 `201` 和流程實例 ID。

`state` 用來比對授權請求與回呼。`nonce` 將 ID token 與這次登入關聯起來，降低重播風險。PKCE（Proof Key for Code Exchange）則要求換碼的一方提出與原始 `code_challenge` 相符的 `code_verifier`。Amy 登入後，瀏覽器仍可能自動帶上 Cookie，後續寫入要求另須驗證 CSRF 防護值。可對照 [OAuth 2.0 安全最佳實務](https://www.rfc-editor.org/rfc/rfc9700.html) 和 [Spring Security 用戶端設定](https://docs.spring.io/spring-security/reference/servlet/oauth2/client/core.html)。

## E.4 建置工作台與啟動本機 Keycloak

以下從 `code-examples/nb-workflow-demo` 執行。指令使用 macOS 或 Linux 的 shell，需要 JDK 25、Node.js 22.21.0、npm、OpenSSL 與 curl。三套專案均有相同的啟動腳本。前端版本見 [package.json](code-examples/nb-workflow-demo/ui/package.json) 與同目錄的 lockfile。

```bash
java -version
node --version
npm --version
(cd ui && npm ci && npm run build)
```

Vue 3.5.47 的建置結果放在 `ui/dist`。Gradle 會在 `processResources` 把檔案放進應用程式。畫面和 API 由同一個來源提供，不必另開 Vite 開發伺服器。若從舊版升級，請重建前端和 JAR，使用新版 Realm。舊版 8180 的公開用戶端與新版的機密用戶端設定不同。

### 方式 A　用 Docker Compose 啟動

先啟動 Docker，再執行 [start-keycloak.sh](code-examples/nb-workflow-demo/scripts/start-keycloak.sh)。本機若沒有映像檔，Compose 會先下載。腳本會等到 Realm 的探索端點就緒才返回。

```bash
./scripts/start-keycloak.sh
docker compose ps
```

[compose.yml](code-examples/nb-workflow-demo/compose.yml) 將容器內的 8080 對應到 `127.0.0.1:8280`。使用 `quay.io/keycloak/keycloak:26.8.2`，容器有自己的 Java 執行環境。Spring Boot、Flowable 與 Gradle 用主機的 JDK 25。

**第一次啟動發生了什麼？**　腳本用 OpenSSL 分別產生兩組 32 位元組的亂數，放在家目錄下的 `.config/nb-book-bff/`。目錄權限為 700，檔案為 600。`bff.properties` 保存 `NB_BFF_SECRET`，`docs.properties` 保存 `DOCS_SECRET`。Keycloak 匯入 Realm 時代入兩個值。Spring Boot 只匯入前者，文件平台只讀後者。這兩組機密不隨 ZIP 散布。不要把機密放進 `VITE_` 環境變數、版控、畫面或診斷報告。查驗 Compose 設定時用 `docker compose config --quiet`，避免輸出展開後的值。

**隔天怎麼繼續？**　執行 `docker compose stop keycloak` 暫停，回來後重跑啟動腳本即可。三套專案共用 `nb-book-bff`，腳本優先啟動既有容器。Keycloak 會略過已存在的 Realm，改匯入檔或重建機密檔都不會同步修改已匯入的設定。請保留原機密檔。此實驗沒有掛載持久化磁碟區（volume），`docker compose down` 會移除這個容器與裡面的練習資料。詳見 [Keycloak 匯入規則](https://www.keycloak.org/server/importExport)。

### 方式 B　直接使用 JDK 25

沒有 Docker 時，從 [Keycloak 26.8.2 發行套件](https://repo.maven.apache.org/maven2/org/keycloak/keycloak-quarkus-dist/26.8.2/) 取得 `keycloak-quarkus-dist-26.8.2.tar.gz`，解壓至全新的專用目錄。以下路徑依實際位置調整。兩種方式只選一種，同時啟動會占用同一個連接埠。

```bash
KC_HOME="$HOME/keycloak-26.8.2" ./scripts/start-keycloak.sh --standalone
```

這條指令使用同一組本機機密，將 Realm 匯入檔放進 `KC_HOME/data/import`，由 `kc.sh start-dev` 啟動。保留此終端機，操作完用 Ctrl+C 停止。兩種方式的 Keycloak 資料各自獨立，即使帳號相同，重建的 Realm 也可能核發不同的主體識別碼。請固定使用同一份 Realm 完成演練。

### 先核對站台，再進入工作台

```bash
curl -fsS http://localhost:8280/realms/nb/.well-known/openid-configuration
./gradlew bootRun --args='--spring.profiles.active=keycloak'
```

第一行輸出中的 `issuer` 應為 `http://localhost:8280/realms/nb`。第二行保持執行。以 `http://127.0.0.1:8181/` 開啟工作台。請保留兩個主機名稱的差別。Cookie 不依連接埠隔離，這裡刻意用 `localhost` 連 Keycloak、`127.0.0.1` 連工作台，也要與登記的回呼網址及發行者完全相符。應用程式與 Keycloak 均限本機教學使用。

## E.5 讀懂匯入檔，才能與公司的設定對接

打開 [nb-realm.json](code-examples/nb-workflow-demo/realm/nb-realm.json)。Realm 可以想成有自己帳號、角色與登入設定的管理範圍。本書建一個 `nb`，另外設定三個教學用戶端（Client）。使用匯入檔即可完成練習，無須額外建立管理員帳號。

| Client ID | 代表哪個程式 | 重要設定 |
|---|---|---|
| `nb-bff` | Spring Boot BFF | 機密用戶端、Standard Flow、PKCE S256。關閉 Implicit Flow 和 Direct Access Grants |
| `nb-api` | Spring Boot 的受保護 API | 持有應用角色，作為存取權杖的受眾，不需要互動式登入 |
| `docs-service` | 第 7 章的文件平台 | 機密用戶端、啟用 Service Accounts、關閉互動登入，只有收件角色 |

若要在獨立練習區手動設定，先建立表中的三個用戶端，再開啟 `nb-bff` 的 Client authentication 和 Standard flow，要求 PKCE S256。將機密交給 BFF 的機密管理機制，並確認 `docs-service` 使用另一組機密。要重現 E.14 的逾期測試，將 `nb-bff` 的 Access Token Lifespan 設為 60 秒。已經匯入的讀者可直接在 JSON 對照粗體標示的欄位，其中 `roles.client` 指 `roles` 底下的 `client`。

1. **roles.client**　在 `nb-api` 建立八個用戶端角色（Client Roles）。人員角色有 `submit`、`ops`、`med`、`fin`、`uw`、`chief`、`audit`。服務角色只有 `receive`。
2. **groups**　建立 `north`、`south`。使用者加入其中一區。教學模型規定每人只屬一區。角色在使用者的 Client Role Mapping 另行授予。
3. **redirectUris、post.logout.redirect.uris 與 webOrigins**　登入回呼只登記 `http://127.0.0.1:8181/login/oauth2/code/keycloak`，登出後只回 `http://127.0.0.1:8181/`。Vue 不向 Keycloak 發出跨來源的換碼要求，`webOrigins` 留空。避免以全域萬用字元解決回呼錯誤。
4. **protocolMappers**　替 `nb-bff` 和 `docs-service` 各加一個 Audience Mapper，將 `nb-api` 放入存取權杖受眾。工作台另加 Group Membership Mapper，保留完整群組路徑，將結果存入 `branches`。這些業務欄位放在存取權杖即可，無須另外寫入 ID token。
5. **defaultClientScopes**　工作台使用 `basic`、`roles` 和 `profile`。檢查 `sub`、`resource_access` 與顯示用帳號是否存在。本例關閉 `fullScopeAllowed`，在 `clientScopeMappings` 指定工作台最多可帶出七個人員角色，文件平台只可帶出 `receive`。這是用戶端的角色上限，還要與該使用者或服務帳號實際取得的角色取交集。例如 Amy 只得到 `submit`、`ops`，不會得到其餘五個角色。
6. **serviceAccountClientId**　將文件平台的服務帳號連到 `docs-service`，只授予 `nb-api` 的 `receive`。若只建立角色，忘了指派給服務帳號，取得權杖仍可能在收件時得到 `403`。

角色預設會依 Realm 或 Client 分別出現在不同聲明。確認自家公司是否使用自訂 Mapper。參考 [Keycloak Server Administration Guide](https://www.keycloak.org/docs/latest/server_admin/index.html) 的 Client Roles、Audience、Client Scopes 及 Service Accounts 說明。

## E.6 用八個帳號驗證分區與角色

工作台的八個人員帳號共用本機練習密碼 `Local-NB-25!`。這些是假資料，匯入檔已公開密碼。第 8 章用其中七個人，Gina 留給換人複審的實驗。

| 帳號 | 分區 | `nb-api` 角色 | 適合嘗試的操作 |
|---|---|---|---|
| `amy` | 北區 | `submit`、`ops` | 進件、查自己的送件、確認收訖 |
| `ben` | 北區 | `uw`、`chief` | 核保、覆核別人核保的案件 |
| `cara` | 北區 | `chief` | 主管覆核，沒有一般核保權 |
| `dan` | 南區 | `uw` | 與北區核保員比較可見範圍 |
| `eve` | 北區 | `med` | 醫務意見 |
| `finn` | 北區 | `fin` | 財務意見 |
| `gina` | 北區 | `uw` | 在第二輪接手 Ben 的案件 |
| `helen` | 北區 | `audit` | 依流程實例 ID 查閱北區決策紀錄 |

**第一次登入**　先以 Amy 送一件八百萬元的 `NB-E01`。登出後換 Ben，可以看到一筆人工核保。先不要處理，換 Dan 再看一次。兩人都有 `uw`，卻只有 Ben 看得到。最後用 Cara 登入，雖然是主管，也沒有一般人工核保待辦。這個差異來自業務授權和流程狀態。

在 `demo` 下只要用右上角切換同名帳號，行為應相同。若用多個分頁登入 Keycloak，瀏覽器可能共用登入狀態。請依序登出登入，或使用不同瀏覽器設定檔。自動測試為每個角色建立獨立瀏覽器環境。

## E.7 在 Spring Boot 中隔離模擬身分與登入驗證

開啟 [application.yml](code-examples/nb-workflow-demo/src/main/resources/application.yml)。共用設定先將 `web-application-type` 設為 `none`，只有符合 `demo | keycloak` 才切換成 `servlet`。兩者使用相同的連接埠和 API。`spring.jackson.deserialization.fail-on-unknown-properties` 設為 `true`，若有人在送件時多傳 `actor` 或 `roles`，解析 JSON 就會失敗。

[CurrentUserProvider](code-examples/nb-workflow-demo/src/main/java/com/example/insurance/nb/security/CurrentUserProvider.java) 的核心介面只有一個動作。

```java
User current();
```

`User` 包含供流程使用的 `Actor`、畫面顯示用的帳號、分區與是否為機器身分。`current()` 每次處理請求時才取得目前身分。不要在共用的 Spring Bean 成員欄位暫存某次登入的人，後續請求可能由另一位同仁發出。

| 追蹤位置 | `demo` | `keycloak` |
|---|---|---|
| 載入條件 | `demo & !keycloak & !walkthrough` | `keycloak & !demo & !walkthrough` |
| 身分提供者 | [DemoUsers](code-examples/nb-workflow-demo/src/main/java/com/example/insurance/nb/security/DemoUsers.java) | [KeycloakSecurity](code-examples/nb-workflow-demo/src/main/java/com/example/insurance/nb/security/KeycloakSecurity.java) |
| 人員從哪裡來 | 只接受名單上的帳號，從伺服器查出角色 | 從本次 Spring Security Context 的 `JwtAuthenticationToken` 讀取 |
| 嘗試混入另一種身分 | 模擬模式收到 Authorization 標頭會拒絕 | 模擬帳號標頭不能取代或覆蓋 JWT |

**試著讓設定出錯**　停止工作台後執行以下命令。預期應用程式啟動失敗，日誌中出現 `Choose only one workflow profile`。移除其中一個 Profile 才能啟動。

```bash
./gradlew bootRun --args='--spring.profiles.active=demo,keycloak'
```

再只啟動 `keycloak`，執行 `curl -i -H 'X-Demo-User: amy' http://127.0.0.1:8181/api/me`，應得到 `401`。這項檢查比觀察畫面上有沒有帳號選單更直接。

### 追蹤兩條安全篩選鏈

先讀 [BffConfig](code-examples/nb-workflow-demo/src/main/java/com/example/insurance/nb/security/BffConfig.java)。它使用 `spring-boot-starter-security-oauth2-client`，把 `nb-bff` 註冊為機密用戶端。回呼網址固定在設定檔，不從任意請求的主機標頭組合。以下是註冊設定的節錄。

```java
var client = ClientRegistration.withRegistrationId("keycloak")
        .clientId("nb-bff").clientSecret(secret)
        .clientAuthenticationMethod(ClientAuthenticationMethod.CLIENT_SECRET_BASIC)
        .authorizationGrantType(AuthorizationGrantType.AUTHORIZATION_CODE)
        .clientSettings(ClientRegistration.ClientSettings.builder().requireProofKey(true).build())
        .scope("openid", "profile").userNameAttributeName("sub")
        .redirectUri(origin + "/login/oauth2/code/keycloak")
        .issuerUri(issuer).jwkSetUri(keys)
        .authorizationUri(base + "/auth").tokenUri(base + "/token").build();
```

- **文件平台**　`KeycloakSecurity.machine` 的優先順序為 1。帶 `Authorization` 的 `/api/` 要求進入這條無狀態的驗證鏈，必須是 `docs-service` 的有效 Bearer 權杖，且只有 `receive` 可以送 `POST /api/receipts`。即使同時帶有人員 Cookie，也無法藉此切回人員權限。
- **人員工作台**　其餘要求由 `BffConfig.browser` 處理。`oauth2Login` 負責登入，保留 Session 和 CSRF 防護。人員不能使用服務收件端點。瀏覽器自己帶人員 Bearer 權杖也無法繞過 BFF。
- **模擬練習**　`demo` 只載入 `DemoUsers`。`WebMode.stateless` 只供模擬和文件平台使用。把它套到人員登入會停用這個範例所依賴的 CSRF 防護。

### 兩個分頁同時要求更新權杖，會發生什麼？

[BffSession](code-examples/nb-workflow-demo/src/main/java/com/example/insurance/nb/security/BffSession.java) 把 [HttpSessionOAuth2AuthorizedClientRepository](https://docs.spring.io/spring-security/site/docs/current/api/org/springframework/security/oauth2/client/web/HttpSessionOAuth2AuthorizedClientRepository.html) 指定給登入流程。它按 Session 保存授權資料。Amy 用兩個獨立的瀏覽器設定檔登入，就會有兩份資料。伺服器不以帳號作為全域快取的唯一鍵。

假設 Amy 在 09:00:00 登入。這個實驗將 `nb-bff` 的存取權杖效期設為 60 秒，更新提前量設為 30 秒。09:00:10 查詢待辦時沿用原權杖。09:00:35 再查詢時，`RefreshTokenOAuth2AuthorizedClientProvider` 會嘗試向 Keycloak 更新。若一直沒有操作，就不會有背景更新。伺服器把閒置 Session 逾時設為 15 分鐘。

在單一 JVM 內，同一個瀏覽器設定檔的兩個分頁共用 Session。BFF 會依序讀取、判斷及更新。先完成的要求保存新授權資料，後來的要求重新讀取，避免重複使用同一枚更新權杖。`synchronized (session)` 的範圍包括重新讀取、更新、驗證與儲存授權資料，不包含後續的核保交易。進入這個篩選器的人員 API 請求都會重新驗證存取權杖，確認 `sub` 與登入者相同，依權杖中的角色建立本次請求專用的 `SecurityContext`。操作結束即還原原本的登入身分。

若 Keycloak 拒絕更新，或驗證發行者、簽章或主體失敗，BFF 會結束該 Session 並回 `401`。Vue 不會自動重送進件或核決。登入後先查要保書和目前待辦，確認先前的寫入結果。權杖效期、Session 閒置時間與補件的七天期限分別由不同機制控管。

## E.8 BFF 如何驗證一枚存取權杖？

以下是為解說而縮短的聲明範例。數值與識別碼都是虛構的，不能拿去呼叫 API。`typ` 在這裡指權杖內容的欄位，與 JOSE 標頭的 `typ` 分開看。

```json
{
  "iss": "http://localhost:8280/realms/nb",
  "sub": "44444444-1111-4222-8333-000000000002",
  "aud": ["nb-api"],
  "azp": "nb-bff",
  "typ": "Bearer",
  "exp": 1800000300,
  "preferred_username": "ben",
  "branches": ["/north"],
  "resource_access": { "nb-api": { "roles": ["uw", "chief"] } }
}
```

如果有人把 `preferred_username` 改成 Amy，或把角色改成 `submit`，簽章就無法通過。也要考慮另一種情況，有人帶著同一個 Keycloak 合法簽發、卻是給其他系統使用的權杖。這時只驗簽章與發行者還不夠。

| 檢查 | 在程式中的位置 | 失敗代表什麼 |
|---|---|---|
| 簽章和驗章金鑰 | `NimbusJwtDecoder.withJwkSetUri(keys)` | 驗章失敗或找不到合適的信任金鑰 |
| `iss`、有效時間 | `JwtValidators.createDefaultWithIssuer(issuer)` | 發行者不符、已過期或尚未生效，時間驗證容許合理時鐘誤差 |
| `exp` 是否仍有效 | 額外的 `contract` 驗證器 | 沒有到期時間或到期時間已過，這一項不加寬限 |
| `aud` | 必須包含 `nb-api` | 這枚權杖沒有發給新契約 API |
| `azp` | 限定 `nb-bff` 或 `docs-service` | 取得權杖的用戶端不在允許清單 |
| `typ`、`sub` | 要求 `Bearer` 和本 Realm 使用的小寫 UUID 格式 | 權杖種類或主體識別不符合本例約定 |

[application-keycloak.yml](code-examples/nb-workflow-demo/src/main/resources/application-keycloak.yml) 固定受信任的發行者與金鑰網址。不要依來路不明的 JWT 自行選擇取公鑰的站台。程式將預設驗證器與附加條件組合在一起，避免增加受眾檢查時意外移除時間或發行者驗證。

```java
decoder.setJwtValidator(new DelegatingOAuth2TokenValidator<>(
        JwtValidators.createDefaultWithIssuer(issuer), contract));
```

這些條件有些是此教學 Realm 的明確約定。例如 OIDC 允許其他形式的 `sub`，其他提供者的存取權杖也不一定帶有相同的 `azp` 或 `typ`。換成公司發行者時，應先核對權杖契約和主體識別方式，再改驗證器及測試。詳見 [Spring Security JWT Resource Server](https://docs.spring.io/spring-security/reference/servlet/oauth2/resource-server/jwt.html)。

## E.9 把 Keycloak 角色對照到候選群組

在 `KeycloakSecurity.convert` 設中斷點。只觀察欄位名稱和測試值，不要把整枚權杖印出來。以 Ben 為例，從 `resource_access` 取出鍵名為 `nb-api` 的物件，讀取 `roles` 陣列，再與人員角色允許清單取交集。

```text
Keycloak 群組 /north                  → User.branch       → 案件可見範圍
nb-api 角色 uw、chief                 → GrantedAuthority  → API 能力
相同代碼放入 Actor.groups             → uw 或 chief       → 與 BPMN 候選群組核對
sub 44444444-1111-4222-8333-000000000002
                                      → actor.id = 44444444111142228333000000000002
```

Spring Security 可依 Scope 建立權限，但本例的角色在巢狀聲明，須明確轉換。程式使用 `SimpleGrantedAuthority("submit")` 配 `hasAuthority("submit")` 的形式。若改採預設 `hasRole("submit")`，要把預期的 `ROLE_` 前綴也納入設計。API 不能因別的 Client 恰好有同名 `submit` 就放行。

這裡假定單一 Realm 和 UUID 形式的 `sub`，所以移除連字號可無損地存入原本 `Actor` 的英數欄位。在 `keycloak` 模式下，`preferred_username` 只用來顯示。分區的規則則是「必須恰好有一個可辨識的分區」。缺少、同時出現兩區，或出現未知區域，一律拒絕。企業若另有專案等非分區群組，應配置專屬群組路徑或 Mapper，不宜直接取陣列第一項。

**小實驗**　Dan 的權杖有 `uw`，呼叫 `GET /api/tasks` 可成功，結果卻不含北區案件。若有人只看 HTTP 狀態就把 `200` 當成所有案件皆可見，會漏掉這一層。測試須一併核對清單內容，並直接嘗試提交北區任務。

## E.10 誰可以啟動哪一個流程？

假設開放 `POST /processes/{key}/start`，由瀏覽器傳入流程鍵和變數。即使限制只有受理人員能呼叫，仍得逐一回答，他能啟動哪些鍵？能否傳入 `chiefResult=APPROVED`？能否自行指定 `route=STP`？

本書把這層選擇留在伺服器。`POST /api/cases` 只接受要保書編號、保額和告知旗標三個欄位。以下是一份有效的請求本文。

```json
{"no":"NB-E02","amount":12000000,"disclosureFlag":true}
```

[DeskApi](code-examples/nb-workflow-demo/src/main/java/com/example/insurance/nb/security/DeskApi.java) 將要求交給 `CaseDesk.start`。在 `keycloak` 模式下，Spring Security 先檢查 `submit`。兩種模式進入業務服務後，都執行相同的判斷。

```java
User user = users.current().human();
user.require("submit");
if (input.amount() == null) throw new IllegalArgumentException();
String id = workflow.submit(input.no(), input.amount(), input.disclosureFlag());
db.update("insert into nb_scope(process_id,branch,amount,started_by) values(?,?,?,?)",
        id, user.branch(), input.amount(), user.actor().id());
return id;
```

先確認操作者是具備受理角色的人員，再呼叫固定的 `nbMasterProcess`。`nb_case` 記錄編號與分流，`nb_scope` 另存進件當時的金額、分區和操作者。外層 `@Transactional` 使兩份資料與嵌入式 Flowable 一起提交。權限檢查失敗時根本不會啟動流程。若寫入範圍資料時才失敗，整筆本地交易也要回滾。

本例只有一種能由人員公開啟動的流程。若公司另有契約變更、理賠或撤件，建議逐一設計命令、角色和資料驗證，每個命令在後端明確對應允許的流程鍵。`simpleNbUnderwriting` 等測試流程並未獲得公開啟動端點。使用者也沒有任意變更流程變數的介面。

## E.11 從可見、認領到完成，逐步擋下越權

先看主流程的兩個任務。

```xml
<userTask id="review" name="人工核保" flowable:candidateGroups="uw"/>
<userTask id="chief" name="主管覆核" flowable:candidateGroups="chief"/>
```

Ben 的角色同時符合這兩行。若只依 `taskCandidateGroupIn` 查詢，他可能看到不該覆核的案件。實際工作台還有以下檢查。

| 時點 | 檢查的欄位與狀態 | 為何要再做一次 |
|---|---|---|
| 列出工作 | 主流程定義、活動中、未認領、符合候選群組 | 不把第 7 章獨立實驗或別人已拿走的工作混進來 |
| 決定顯示哪些按鈕 | 分區、節點允許值、曾否核保、原保額與分流 | 讓畫面只呈現這個人目前能做的決定 |
| 收到決定 | 從登入身分重取分區，依流程實例 ID 與任務 ID 重查 | 避免拿舊頁面去完成新一輪待辦 |
| 執行核決 | 核對群組、節點、額度與本案所有核保紀錄 | 阻擋修改要求、跨區及自行覆核 |
| 認領並完成 | `claim`、時間檢查、寫入 `nb_decision`、`complete` | 任一失敗都應回滾，避免留下半筆決定 |

工作台在 `GET /api/tasks` 回傳每列的 `id`、`taskId`、`step` 和 `choices`。例如一千兩百萬元的一般人工件，Ben 得到 `ESCALATE`、`NEED_DOCS`、`REJECTED`。他若自行傳入 `APPROVED`，額度檢查回 `403`。若選擇送主管，新的主管待辦也不能由 Ben 完成。

檢查職務分離時使用[業務服務](code-examples/nb-workflow-demo/src/main/java/com/example/insurance/nb/NewBusinessWorkflow.java)內的查詢。條件中沒有「最後一次」。

```sql
select count(*) from nb_decision
where process_id=? and step='review' and actor=?
```

以兩千萬元的雙軌件為例，第一次核保由 Ben 要求補件，第二次由 Gina 核准。Ben 仍屬於 `chief` 候選群組，但工作台會排除這份待辦。即使他直接提交覆核決定，後端也會因他參與過第一輪核保而拒絕。看到零筆核保紀錄只能說「沒查到此人簽過」，尚須核對歷史是否完整。正式資料遷移時若舊紀錄缺漏，應先隔離案件再核對，避免讓資料缺口產生授權。

**關於預先認領**　本書採短交易，不提供把工作鎖在某人名下一整天的 API。若公司需要先認領，應另訂認領、退回、轉派和提交規則。提交時要核對現在的負責人與目前有效的權限。主管轉派也要記錄原負責人、目標人員、執行者及原因。工作清單的逐案查詢適合小型教材，正式大量待辦須改成具分區條件、分頁與適當索引的查詢，寫入時仍要重查。

## E.12 Vue 3 如何登入、寫入和登出？

打開 [main.js](code-examples/nb-workflow-demo/ui/src/main.js) 和 [App.vue](code-examples/nb-workflow-demo/ui/src/App.vue)。Vue 的第一個判斷是 `GET /mode` 回傳什麼。只有 `demo` 可以送 `X-Demo-User`。在 `keycloak` 模式下，沒有帳號選單，前端也沒有 Keycloak SDK、用戶端機密或更新權杖的計時器。

### 如何安全送出一筆核決？

假設 Ben 正要按「要求補件」。如果網站只檢查 Cookie，別的網頁可能誘使瀏覽器發出帶有登入狀態的要求。這類風險稱為跨站請求偽造（CSRF）。因此，Vue 在登入後從 `GET /api/csrf` 取得 `value`，寫入時才把它放進標頭。下列程式節錄自 `api` 函式。

```javascript
const headers = {}
if (mode === 'demo') headers['X-Demo-User'] = demoName
if (body) {
  headers['Content-Type'] = 'application/json'
  if (mode === 'keycloak') headers['X-CSRF-TOKEN'] = csrf
}
const response = await fetch('/api/' + path, {
  headers, method: body ? 'POST' : 'GET', body: body ? JSON.stringify(body) : undefined,
  credentials: mode === 'keycloak' ? 'same-origin' : 'omit', redirect: 'error', cache: 'no-store'
})
```

`HttpOnly` 讓前端 JavaScript 無法以 `document.cookie` 讀取 Session Cookie。`SameSite=Lax` 配合本例從 Keycloak 頂層導向回來的 GET 回呼。`credentials: 'same-origin'` 表示這次 fetch 只在同源要求附帶憑證。這些措施配合 [Spring Security CSRF 防護](https://docs.spring.io/spring-security/reference/servlet/exploits/csrf.html) 使用。若同源頁面出現跨網站指令碼攻擊（XSS），惡意程式仍可能代替使用者操作，須另外保護頁面、依賴套件與輸入輸出。

| 端點 | 允許的操作 | 正常回應 |
|---|---|---|
| `GET /mode` | 讀取本機目前的工作台模式，不含使用者資料 | `200` |
| `GET /api/csrf` | 僅 `keycloak` 模式，由已登入的人員取得 CSRF 防護值 | `200` |
| `GET /api/me` | 取得自己的教學帳號、區域及權限 | `200` |
| `POST /api/cases` | 受理人員進件 | `201` 與流程實例 ID |
| `GET /api/cases` | 受理人員查同區、自己送出的案件 | `200` 與清單 |
| `GET /api/tasks` | 依登入人員篩選可處理待辦 | `200`，允許空清單 |
| `POST /api/cases/{id}/tasks/{taskId}/decisions` | 傳送如 `{"choice":"ESCALATE"}` 的決定 | `204`，沒有回應本文 |
| `GET /api/cases/{id}/audit` | 稽核人員查同區個案紀錄 | `200` |
| `POST /api/receipts` | 限文件平台服務帳號 | `202` 與套用狀態 |

### 換人時，為何多了一個確認畫面？

1. Helen 按「登出」。Vue 以表單送出 `POST /logout`，表單的 `_csrf` 欄位帶著防護值。直接呼叫未帶防護值的 POST 會被擋下。
2. Spring Security 讓本機 Session 失效，清除 `NBSESSION`，再把瀏覽器導向 Keycloak。網址只帶 `client_id` 與已登記的 `post_logout_redirect_uri`，避免讓 ID token 出現在網址和瀏覽紀錄中。
3. **在 Keycloak 按下確認登出**。如果在此時關閉視窗，工作台已登出，Keycloak 的單一登入可能仍有效。完成確認後回到首頁，再次顯示登入頁，才能交給下一位同仁。

跨裝置登出還須規劃通知及 Session 對應。參考 [OIDC 登出規格](https://openid.net/specs/openid-connect-rpinitiated-1_0.html) 與 [Spring Security 登出機制](https://docs.spring.io/spring-security/reference/servlet/oauth2/login/logout.html)。

## E.13 文件平台為什麼不能用 Amy 的帳號？

Amy 離職後，保戶上傳的文件仍須送達。若平台共用 Amy 的帳密，公司很難分辨是 Amy 人工確認、程式通知，還是有人借用了她的身分。

[第 7 章](#chapter7)的 [receipt.mjs](code-examples/nb-workflow-demo/scripts/receipt.mjs) 模擬獨立後端程式，使用 `docs-service` 自己的憑證。打開程式，沿著要求讀一次。

1. 文件平台向 `/realms/nb/protocol/openid-connect/token` 送出 `grant_type=client_credentials`，以 HTTP Basic 提供本機教學用戶端的識別與密鑰。Basic 的編碼不提供加密，正式服務須走 HTTPS。
2. Keycloak 根據服務帳號授權核發存取權杖。它的 `azp` 是 `docs-service`，受眾包含 `nb-api`，角色為 `receive`。
3. `KeycloakSecurity.convert` 把服務帳號可使用的能力限在 `receive`。即使權杖又帶了 `submit` 也不會轉成進件權。反過來，人員用戶端拿到 `receive` 也不會變成文件平台。
4. `DeskApi.receive` 再檢查機器身分與角色，驗證事件編號、照會參照，再交給 `ReceiptLab` 存入 inbox。這一步沒有任何人工核保決定。

從專案根目錄執行 `node scripts/receipt.mjs`。同一通知送兩次會收到兩次 `202 PENDING`。真正走到 `APPLIED` 的條件請看第 7.6 節。若把角色改成 `submit`，平台也不應有權送件。

本書刻意把服務身分的允許清單與人員分開。程式依據驗證過的 `azp` 和角色辨識服務，用戶端的設定也是這份約定的一部分。`docs-service` 只開放服務帳號流程。若公司允許同一個 Client 同時發人員和機器權杖，就要另外定義可驗證的主體條件或拆成不同 Client。

`receipt.mjs` 優先讀取 `DOCS_SECRET`，本機也可讀取 E.4 產生的 `docs.properties`。在企業環境中，BFF 和文件平台應各自使用受管制的機密來源，隔離作業系統帳號、讀取權限和輪替程序。教學版同一位本機使用者可讀取兩個檔案，不能當成正式環境的權限隔離。

## E.14 驗證要分三層，失敗時才知道往哪裡查

### 第一層　不開 Keycloak，跑兩套相同行為

```bash
./gradlew test --tests '*DemoApiTest' --tests '*KeycloakApiTest'
```

[DeskContract](code-examples/nb-workflow-demo/src/test/java/com/example/insurance/nb/security/DeskContract.java) 包含六項共用行為。兩個子類別各執行一次。每一項都透過 HTTP 進入同一個後端，測試再從引擎與資料表檢查副作用。

| 案例 | 預期看到的證據 |
|---|---|
| 進件授權、冒填身分、重複編號 | 被拒絕時未建案。合法送件回 `201`，再送相同編號回 `409`，仍只有一個實例 |
| 候選群組、跨區、過期任務 | 未授權者查不到也不能送出，原任務仍未被認領 |
| 一千萬元與多一元 | 前者核准後直接排入出單工作，後者要另一位主管，覆核前工作數為零 |
| 雙軌、換人複審、查核與出單 | 首輪核保員不能覆核。稽核頁列出六筆決定，該流程在 `nb_case` 有一筆已填入保單號碼的紀錄 |
| 文件服務的權限邊界 | 重複通知只存一列，換照會參照被拒，不能啟動新契約 |
| 先通知再建立訂閱 | 重送只喚醒一次，`verify` 的任務 ID 不變 |

[DemoApiTest](code-examples/nb-workflow-demo/src/test/java/com/example/insurance/nb/security/DemoApiTest.java) 另驗證未知帳號和模式限制，共八項。[KeycloakApiTest](code-examples/nb-workflow-demo/src/test/java/com/example/insurance/nb/security/KeycloakApiTest.java) 使用隨機連接埠、暫用 RSA 金鑰及測試用的權杖與公鑰端點。測試模擬授權回呼，讓真正的 Spring Security 送出用戶端驗證資料和 PKCE 驗證值，再建立 Session。它也驗證錯誤簽章、發行者、受眾、主體、到期時間、權杖種類、角色來源和多分區等情況，共十九項。

**三個容易漏掉的反例**　有效的人員 Bearer 權杖無法代替 Session。Amy 的第一個 Session 取得的 CSRF 值不能用來登出第二個 Session。模擬更新遭拒後，舊 Session 不能再操作。這一層沒有執行 Keycloak 的登入頁與 Realm 匯入，下一層才能確認實際設定。

### 第二層　實際登入，重做第 8 章

先建置 Vue，啟動 Keycloak 及 `keycloak` 模式後端。另開終端機執行下列指令。機器已有 Google Chrome 可改用第 8.5 節的指令。

```bash
cd ui
npx playwright install chromium
npm run test:e2e
```

[desk.spec.js](code-examples/nb-workflow-demo/ui/tests/desk.spec.js) 開啟七個獨立的瀏覽器環境，用實際帳號登入。核對輸出的 `執行模式 keycloak`，以及最後的 `1 passed`。測試直接以登入身分向 API 重送畫面沒有提供的操作。如果只靠隱藏按鈕，這裡就會失敗。測試也檢查稽核頁的決定筆數、不同操作者、模擬保單與登出。可換成 `demo` 再執行一次比較兩條路。

**驗證後端更新**　在 `ui` 目錄執行 `CHECK_RENEWAL=1 PW_CHANNEL=chrome npm run test:e2e`。腳本在 Amy 登入後等 63 秒，再以原 Session 直接要求 `GET /api/me`，禁止自動跟隨重新導向。預期仍是 `200` 與 `amy`。若以 `./gradlew bootRun --args='--spring.profiles.active=keycloak --logging.level.nb.bff=INFO'` 啟動後端，可在後端看到 `BFF_REFRESH_OK`。這個記號只在成功保存更新結果後寫出，不含憑證。

**自己驗收一次**　開啟瀏覽器開發工具，網路面板保留跨頁紀錄，只檢查名稱，不複製登入資料。登入時看得到 `code` 與 `state` 的回呼，應看不到由瀏覽器呼叫 Keycloak 的 `/token`。送件時會帶 Cookie 和 `X-CSRF-TOKEN`，沒有 `Authorization: Bearer`。檢查 `/api/me` 和 `/api/csrf`，前者只有工作台所需的身分資訊，後者只有防護值。不要匯出含憑證的 HAR 檔。

`desk.spec.js` 也查驗工作台回應、網址、瀏覽器儲存區、Cookie 屬性、CSRF 值缺漏或錯誤、未授權登出，以及重用登出前 Cookie 是否得到 `401`。劇本以外的路徑仍須審查。

**加做一次換人複審**　另建一件兩千萬元的案件，依第 8.5 節做到 Amy 確認收訖。第二輪改由 Gina 核准，再換 Ben 查看主管待辦。Ben 只參與第一輪，依然不能覆核。換 Cara 完成後，請 Helen 核對兩次核保和一次主管覆核的操作者，應看到三個不同的識別碼。這項額外演練可檢查系統是否只比對最後一位核保員。

### 第三層　服務帳號與設定隔離

從專案根目錄執行 `node scripts/receipt.mjs`。再用 E.7 節的 curl 指令確認只有模擬帳號標頭時，Keycloak 模式仍回 `401`。最後停止工作台，執行 `./gradlew clean build`，應有 94 項 JUnit 通過。瀏覽器及服務帳號腳本另外驗收，不計入這個數量。

### 按症狀查，不要先放寬權限

| 現象 | 先看哪裡 | 預期的修法 |
|---|---|---|
| 首頁沒有工作台，API 卻正常 | `ui/dist/index.html`、JAR 的 `static` | 建置前端後重新執行 Gradle |
| Keycloak 顯示回呼網址無效 | 瀏覽器主機、連接埠、末尾斜線與 Client 設定 | 核對 E.5 的完整登入回呼網址，以及另外登記的登出後返回網址 |
| 更改匯入檔卻沒有效果 | 日誌中是否略過已存在的 Realm | 在專用練習環境重新匯入乾淨副本 |
| `400` | JSON 欄位或決定代碼 | 移除角色、任意變數等多餘欄位，依 `choices` 送出 |
| `401` | 首次 `/api/csrf` 是否尚未登入、Cookie 是否有效、BFF 機密、發行者與受眾 | 核對發行與驗證設定。不要停用驗章 |
| `403` | Client Role、分區、限額、是否曾核保 | 先檢查寫入時的 CSRF 值，再查人員與案件的關係 |
| `409` | 編號重複、舊待辦、補件到期或事件衝突 | 重查案件與歷史，先確認上次操作有沒有成功 |
| `200` 但待辦是空的 | 尚在會審、已換輪次、分區不同或職務分離 | 對照真正的活動節點和操作者 |
| 公鑰端點無法連線 | Keycloak 是否可達、金鑰快取與更新日誌 | 復原受信任的公鑰來源。已快取的金鑰有時仍可用，不得切換為模擬身分 |

## E.15 從本機實驗到公司系統，還差什麼？

把問題改成「Ben 在上午十點被撤銷主管職務，他九點五十九分取得的權杖還能不能用？」答案要看授權資訊的時效。Realm 預設存取權杖效期為 300 秒，`nb-bff` 另縮短為 60 秒，BFF 在本機驗章。已簽發的 JWT 可能在角色被撤銷後的一段時間內仍通過驗證。登入站登出也不代表所有 API 立刻知道該權杖已失效。

因此，主管覆核等高影響操作應先訂出撤權最晚多久要生效，再選擇對應方法。短效權杖能縮短撤權延遲。需要立即生效時，可在核決前查核目前的人員授權資料，或評估線上權杖狀態檢查及撤銷機制。若來源無法查詢，明訂暫停核決的處理方式。請另外測量延遲、快取失效與中斷時的行為。

| 上線前的問題 | 本例做到哪裡 | 公司還要補哪些證據 |
|---|---|---|
| 瀏覽器如何保護工作階段？ | 本機 HTTP、HttpOnly、SameSite=Lax | 強制全程 HTTPS 與 Secure，限制主機與代理信任，檢查 XSS、CSRF 和回呼日誌遮罩 |
| BFF 後端有多台時怎麼辦？ | 記憶體 Session，單一 JVM 內同步更新 | 設計共用 Session 儲存、保護與清除敏感資料、跨節點協調更新，驗證輪替和故障切換 |
| 離職或停權多久生效？ | 本機驗章，閒置逾時及主動登出 | 設定撤權時限、集中撤銷 Session，測試單一登出與重新驗證 |
| 能否錯把模擬設定帶上線？ | 互斥 Profile、模擬站只綁本機 | 部署流程禁用模擬模式，移除測試 Realm、公開帳密及替身 |
| 同一人有兩個帳號怎麼辦？ | 單一發行者、每人一個 `sub` | 對映唯一員工識別，核對代理、調職、停權和再任用 |
| 同一部門所有商品都能核保嗎？ | 兩區、單一商品、單一核准額度 | 商品、幣別、累計保額、授權期間與核決規則版本 |
| 案件進件後能否修改保額？ | 依進件原值，沒有變更入口 | 變更版次、重新分流、作廢過期意見與重新簽核 |
| 誰能操作管理功能？ | 稽核唯讀，沒有流程管理 API | 區隔平台管理、業務覆核與事故處置，敏感操作留存核准紀錄 |
| 如何追查一次越權嘗試？ | 交易中保留成功進件與決定 | 另留拒絕與角色異動紀錄，管制查閱、保存及完整性 |
| 環境和失效情境是否可靠？ | 單機、開發登入站、H2 與模擬核心 | TLS、金鑰輪替、登入站備援、持久化、多人競爭與錯誤復原 |

**最後一題**　Ben 在第一輪要求補件後調到另一區。Gina 接手第二輪並建議核准。幾天後 Ben 調回原區，也取得主管權限。他現在能否覆核？依本書規則，仍然不能。一次正確的登入、目前的主管角色和新的分區資料，都不會抹去他曾經參與核保的事實。

---

<a id="appendix-f"></a>

# 附錄 F　Apache Kafka 基礎與開發環境建置

這份附錄供第 11 至 15 章使用。只讀到第 10 章，無須安裝 Kafka。若第一次接觸 Kafka，先做 F.1 至 F.3，等看過出單命令再回來讀消費進度。

## F.1 先分清楚哪個程式在哪裡跑

開兩個終端機。先在第一個終端機啟動 Kafka 並完成訊息練習。到了 F.4，再用第一個終端機執行工作台，第二個終端機觀察 Kafka。兩個終端機都先進入 `code-examples/nb-microservices-kafka`。本附錄使用 macOS 或 Linux 的指令，Python 僅用標準函式庫。

```bash
java -version
./gradlew --version
python3 --version
docker version
docker compose version
docker compose -f kafka.yml config
```

| 位置 | 程式 | 本書配置 |
|---|---|---|
| 主機 | 四個 Spring Boot JVM | Temurin 25，8181～8184，僅限 127.0.0.1 |
| 主機 | 建置與啟動 | Gradle Wrapper 9.3.1、Python 3.10 以上，Vue 另需 Node.js 22.21.0 與 npm |
| 容器 | Kafka 4.2.2 | 練習用 19092，自動故障測試另開 29092 |
| 容器或主機 | Keycloak 26.8.2 | `localhost:8280`，只有實際登入模式需要 |

若 `docker version` 只列出用戶端資料，先啟動 Docker Engine 或 Docker Desktop。macOS 有多個 JDK 時，可在同一個終端機設定以下環境。

```bash
export JAVA_HOME="$(/usr/libexec/java_home -v 25)"
export PATH="$JAVA_HOME/bin:$PATH"
```

Gradle 能取得 Java toolchain，啟動腳本卻直接找 PATH 中的 `java`，所以兩者都要確認。使用公司環境時，請先依內部規範設定套件來源。這裡僅連線本機教學 Broker，不會自動搜尋公司的 Kafka 叢集。

## F.2 啟動 Kafka 並確認真的可以查詢

```bash
docker compose -f kafka.yml up -d broker
docker compose -f kafka.yml ps
docker compose -f kafka.yml exec -T broker \
  /opt/kafka/bin/kafka-topics.sh --bootstrap-server 127.0.0.1:19092 --list
```

第一次查詢時，若指令成功結束卻沒有列出主題，表示目前還沒有可列出的主題。容器已經啟動時，Broker 可能還在初始化。若遇到連線失敗，稍候再試，並看 `docker compose -f kafka.yml logs --tail=60 broker`。

[隨書設定](code-examples/nb-microservices-kafka/kafka.yml) 把兩個角色放在同一個程序。Broker 接收與提供訊息，Controller 以 KRaft 管理叢集中繼資料。本機單節點不另裝 ZooKeeper。Docker 將具名磁碟區（volume）掛載到容器內的 `/var/lib/kafka/data`，這個位置可供映像檔內的服務帳號寫入。可對照 [Apache Kafka Quickstart](https://kafka.apache.org/42/getting-started/quickstart/)。

**為什麼連得上 bootstrap，後面卻連不到？** 用戶端先透過初始位址取得叢集資訊，再連向 Broker 公告的位址。`listeners` 描述在哪裡接聽，`advertised.listeners` 描述用戶端接下來該連哪裡。本書的 JVM 都在主機上，所以公告 `127.0.0.1:19092`。如果把 Java 也放進另一個容器，該容器的 `127.0.0.1` 就指向它自己，需另規劃內外部 Listener 與名稱解析。

## F.3 發出第一筆訊息，換一個讀取者再看一次

```bash
./gradlew clean bootJar
python3 lab.py lesson
```

從 `LESSON_OK` 那行複製完整 Topic 名稱。把下面的 `nb1234567890.practice` 換成剛才印出的值。第一次請只讀練習主題。

```bash
topic=nb1234567890.practice
docker compose -f kafka.yml exec -T broker \
  /opt/kafka/bin/kafka-console-consumer.sh \
  --bootstrap-server 127.0.0.1:19092 --topic "$topic" \
  --from-beginning --max-messages 1 --timeout-ms 6000 \
  --formatter-property print.key=true \
  --formatter-property print.offset=true \
  --formatter-property print.partition=true
```

預期看到 `Partition:0`、`Offset:0`、`NB-1101` 和 `READY`。Spring 的 listener 已讀過這筆，新的讀取者仍能從保留的紀錄再讀一次。命令沒有指定工作台現有群組，避免和正式練習的消費者競爭。

每次 `lesson` 都另產生一個前綴。`demo` 等持久化模式則重用原有前綴。重跑練習會在 Broker 留下不同練習主題，`stop` 只停止容器，仍保留資料。

## F.4 看看保單服務到底落後多少

先在第一個終端機執行 `(cd ui && npm ci && npm run build)`，再執行 `./gradlew bootJar`。即使 F.3 已建置過後端，前端建置後也要重新打包。接著執行 `python3 lab.py demo` 並保持執行。

開啟 `http://127.0.0.1:8181/`，以 Amy 送一件 `F-4`，保額輸入 `3000000`，取消勾選「告知需人工檢視」。等「我的送件」顯示 `LAB-F-4`，再到第二個終端機執行下列命令。重做練習時請換新編號，例如 `F-5`，相應的保單號碼會是 `LAB-F-5`。

```bash
prefix=$(cat .lab/demo/namespace)
docker compose -f kafka.yml exec -T broker \
  /opt/kafka/bin/kafka-topics.sh --bootstrap-server 127.0.0.1:19092 \
  --describe --topic "$prefix.policy"

docker compose -f kafka.yml exec -T broker \
  /opt/kafka/bin/kafka-consumer-groups.sh \
  --bootstrap-server 127.0.0.1:19092 \
  --describe --group "$prefix.policy"
```

| 欄位 | 讀法 |
|---|---|
| PARTITION | 這一列統計哪個分割區 |
| CURRENT-OFFSET | 群組目前已提交的接續位置 |
| LOG-END-OFFSET | 分割區日誌的尾端位置。若從 0 起算且只有一筆位移為 0 的紀錄，尾端位置就是 1 |
| LAG | 兩個位置的差距，用來觀察消費進度 |
| CONSUMER-ID | 目前負責的成員，群組停止時可能沒有活躍成員 |

假設尾端為 325，已提交位置為 300，差距是 25。這是位移差，不能直接當成「還有 25 張不同保單」。同件重送、查詢命令和位移間隙都會影響解讀。若從未提交，欄位可能尚無數值。若群組沒有活躍成員，仍可能查到先前提交的進度。

`auto-offset-reset: earliest` 用於找不到有效提交位置的情況。原群組已有可用進度時，重啟會依該進度接續。不能只靠改成 earliest 來重播指定案件。參考 [Kafka 消費者設定](https://kafka.apache.org/42/configuration/consumer-configs/)。

## F.5 讀者常遇到的操作問題

| 現象 | 優先檢查 |
|---|---|
| 8181 已有人使用 | 是否仍有上一個專案的工作台，回原終端機用 Ctrl+C 停止 |
| 找不到 `app.jar` | 先在正確專案根目錄執行 `./gradlew bootJar` |
| API 可用，首頁沒有工作台 | 先在 ui 建置 Vue，再打包後端。不可在服務執行期間覆蓋 JAR |
| `Topic ... not present in metadata` | Broker 是否就緒、指定前綴、服務啟動時的 KafkaAdmin 是否成功建立主題 |
| 看得到 Topic，卻一直找不到案件 | 對照 `.lab/demo/namespace` 或 `.lab/keycloak/namespace`，確認使用同一個模式 |
| H2 檔案已鎖定 | 檢查是否已有 JVM 使用該資料目錄。不要移除鎖定檔來強行開啟 |
| 重跑同一編號回 409 | 同模式會保留案件。先查既有案件，新的練習改用新編號 |
| 容器日誌顯示 AccessDeniedException | 確認具名磁碟區的掛載位置與服務帳號的寫入權限，避免任意放寬整個主機目錄權限 |

平常停止練習時，先用 Ctrl+C 關閉 JVM，再依需要停止練習 Broker。`kafka.yml` 與 Keycloak 的 `compose.yml` 分屬兩組服務。

```bash
docker compose -f kafka.yml stop broker
docker compose -f kafka.yml start broker
```

啟動後請重新執行 F.2 的 Topic 清單命令，確認可用再啟動工作台。若清除 Broker 資料但保留原有 H2，已標為發送的資料不一定還在 Kafka。反過來只刪除 H2，也可能失去訂閱與去重紀錄。重建練習環境時，使用全新目錄及新的識別前綴比較容易查證。

## F.6 本機設定與企業環境的距離

本例只有一個節點，複寫因子為 1。即使設定 `acks=all`，也只有領導副本可以確認寫入。節點故障時，沒有其他副本可以接手。本書驗證暫停及重啟，不涵蓋磁碟損毀。實際部署需一起設計副本分布、最小同步副本數、保留容量與失效演練。

Keycloak 保護工作台與流程 API。教學 Kafka 採 PLAINTEXT。服務使用獨立憑證與適當的 TLS、SASL 及 ACL，需要在部署環境另外設定。可參考 [Kafka 安全性概覽](https://kafka.apache.org/42/security/security-overview/)。

尤其要留意本書的共用 `.workflow`。即使只讓三個參與服務寫入，它們仍然共用一個可寫位置。若要確保只有保單服務可以回報出單，可以把結果依來源拆成不同 Topic，分別限制寫入者，由接收端對照 Topic、動作及原始命令。DLT 也可能帶有原始內容及例外資訊，必須限制讀取、遮罩及保存期間。

---

<a id="appendix-g"></a>

# 附錄 G　微服務常用設計模式與名詞解釋

這份附錄可以當作設計審查清單。拿一張要保書，沿著每一個系統交界問「誰保存了什麼、如何知道對方收到、同一件再來一次會怎樣」。若答案只有「有寫日誌」，再往下追問重啟後是否能接續，以及誰有權採取下一步。

## G.1 先分辨手上的識別碼

假設服務重新發布 `NB-1501` 的出單結果，同一分割區內兩筆紀錄的位移分別是 84 和 92。把它們放進同一張表，就能看出什麼應該相同。

| 名詞 | 這個案例中的值 | 重送時 |
|---|---|---|
| 案件編號／Business Key | NB-1501 | 相同，指同一張要保書 |
| 操作識別碼／Operation ID | NB-1501:ISSUE:1 | 相同，要求同一次出單 |
| 訊息識別碼／Message ID | NB-1501:ISSUE:1:RESULT | 相同，重送同一份結果 |
| Kafka Key | NB-1501 | 相同，用於分割與核對 |
| Topic、Partition、Offset | 結果主題、P0、84 或 92 | 重新發布可能有新位置。原紀錄重讀則位置相同 |
| 流程實例 ID | `dispatch.process_id` | 相同，找到原本的流程 |
| 執行路徑 ID／Execution ID | 由有效訂閱查詢 | 第一次已成功就不該再有相同等待點 |
| 追蹤識別碼／Trace ID | 各次呼叫的追蹤資料 | 可能改變，不能當去重鍵 |

**關聯（Correlation）** 回答該找哪一件、哪一輪、哪個等待點。**因果關係（Causation）** 回答是哪一個命令或事件引發這次結果。本書能從 `:RESULT` 找到對應的命令。複雜系統常另外保存 `correlationId`、`causationId` 與獨立的事件 ID，方便串起一對多的處理。

**BFF（Backend for Frontend）**　工作台專用的後端。基礎專案把 BFF 和流程引擎放在同一個應用程式中。兩套微服務專案的 BFF 則位於 `workflow-service`，接收瀏覽器的 Session Cookie，向 Keycloak 換取、保存與更新人員權杖。Session ID 隨登入變動，不能作為案件、訊息或出單的冪等鍵。使用者登出後，已提交的出單命令仍由服務自行處理。

## G.2 交易與一致性

| 名詞 | 解釋 | 本書的反例或界線 |
|---|---|---|
| 本地交易 Local Transaction | 一個交易管理範圍內的異動一起提交或回滾 | 第 9 章同一筆 SQL 放在交易外，結果就不同 |
| 原子性 Atomicity | 已納入交易的異動全部成立或全部不成立 | 寄出去的信、遠端已提交的保單不會自動撤回 |
| 隔離性 Isolation | 並行交易之間可看見哪些資料與變化 | 在本交易可查到新 Job，其他連線可能還看不到 |
| 持久性 Durability | 已提交資料在承諾的故障範圍內得以保存 | 記憶體 H2 重啟即消失，檔案 H2 仍依賴本機磁碟 |
| 最終一致性 Eventual Consistency | 在更新停止、必要訊息能送達且復原機制持續運作等條件下，各方觀察逐步一致 | 若一筆回覆永遠停在 DLT，光等時間不會改善 |
| 兩階段提交 2PC | 交易協調者先要求參與資源準備，再決定整體提交或回滾 | 所有參與者須支援相應協定，普通 REST 呼叫不會自動加入 |
| Saga | 多個本地交易串成一個業務過程，以後續動作及補償處理失敗 | 中間狀態可被其他交易觀察，不能假設具備全域隔離 |

**小題**　保單服務已建單，流程服務預計十分鐘內補登。能不能把這十分鐘叫作「最終一致性」就結案？不能。十分鐘是服務目標，還要定義超過多久告警、誰負責查詢與如何補登。判斷是否完成要有可比對的業務條件，例如相同操作兩端保單號碼相符，且沒有尚待處理的矛盾回覆。

## G.3 訊息傳遞的設計模式

| 模式 | 解決的問題 | 本書定位 |
|---|---|---|
| Idempotency 冪等性 | 同一意圖執行多次時，控制可觀察的業務效果 | `result_log` 加上保單主鍵。HTTP 狀態或回覆時間可以不同 |
| Transactional Outbox | 本地異動提交後卻沒有留下要送的命令 | `bus_outbox` 與業務更新同交易 |
| Inbox／Idempotent Consumer | 接收端重複處理訊息 | `bus_inbox` 與本地業務效果同交易 |
| Polling Publisher | 從待送表找出尚未發送的資料 | `Bus.publish` 定期輪詢 |
| CDC 變更資料擷取 | 透過資料庫變更紀錄等方式發布異動 | 可作為發布機制的另一種選擇，本書沒有建置 CDC |
| Request–Reply 請求與回覆 | 要求另一個服務做事，之後取得對應結果 | `NB-1501:ISSUE:1` 與 `NB-1501:ISSUE:1:RESULT`，等待狀態由 BPMN 保存 |
| Dead Letter Topic 死信主題 | 將無法正常處理的紀錄隔離供查核 | 第 15 章測試 09，沒有自動重播 |
| Reconciliation 對帳 | 比對雙方已保存的業務事實 | `QUERY`、`reconcile` 與人工查核，未建置企業批次對帳 |

`At-most-once`（至多一次）表示可能完全沒收到，但不會重複投遞。`At-least-once`（至少一次）表示在約定的故障與復原條件下至少投遞一次，也可能重複，接收端須能承受重送。`Exactly-once` 必須說明「哪種效果、在哪一個系統邊界、依賴哪些前提」。本書把驗收條件寫成可以直接查證的結果。同一筆出單命令即使重送多次，保單資料庫中該案仍只有一張保單，工作台最終也會顯示相同的保單號碼。

## G.4 四種容易混在一起的復原動作

| 復原動作 | 適用情境 | 具體操作 |
|---|---|---|
| Retry 重試 | 同一次要求因暫時性故障未能取得結果 | 使用原操作 ID，限制次數、間隔及總時間 |
| Replay 重播 | 有一筆保存下來的紀錄需要再被處理 | 確認作用範圍、版本、去重狀態及授權，再重新投遞 |
| Rollback 回滾 | 本地交易尚未成功提交 | 撤回同筆交易內的異動 |
| Compensation 補償 | 前一步已提交，現在業務上需要抵銷其效果 | 另立操作 ID，以 RELEASE 釋回已占用的額度 |

**再問一步**　釋回命令本身逾時，究竟是補償還是重試？相對於先前的 RESERVE，RELEASE 是一筆補償。再次送出同一個 RELEASE，則是對該補償作業的重試。這兩個詞描述不同層次。

另外兩個常見手段是**退避（Backoff）** 與**斷路器（Circuit Breaker）**。前者調整兩次嘗試的間隔，加入隨機抖動可降低大量案件同步重試的尖峰。後者在錯誤率等條件達門檻時，暫時減少向故障服務發送請求，之後以有限請求探測恢復情況。斷路器本身不負責永久保存待辦。本書的 Kafka 監聽器採固定間隔、有限次重試。Outbox 發布器會在後續輪詢繼續嘗試，未設總次數上限。範例未實作斷路器。

## G.5 工作卡住了，該查引擎、待送表還是 Kafka？

| 看到的東西 | 工作停在哪裡 | 第一個要問的問題 |
|---|---|---|
| Flowable Dead Letter Job | 引擎背景工作未完成 | 該次 Delegate 是否已產生外部副作用？ |
| Outbox 長時間未送 | 發布者尚未成功更新發送標記 | Broker 是未收到，還是已收到但本地註記失敗？ |
| Kafka DLT | 消費端無法處理原紀錄 | 是格式、權限、版本、去重衝突，還是暫時性技術錯誤？ |

只有第一種適合先從 Flowable 的管理工具著手。把一筆 Kafka DLT 當成新的要保書重新啟動，會丟失原來的核保決定與等待關聯。

## G.6 讀完這本書，試著主持一次設計審查

**題目**　公司決定增加一個「高保額再保確認」步驟。再保服務可能兩天後才回覆，中途可以補送一次新資料。舊版結果即使較晚到，也不能核准新版案件。你會怎麼設計？

1. 先確認業務版本。把要保書編號與再保送審輪次組成關聯依據，保存送審快照。相同輪次的技術重試沿用同一操作 ID。
2. 以 User Task 或規則決定何時送審，將命令與等待狀態一起提交。每次回覆核對案件、動作、輪次、來源和內容。
3. 若第 1 輪在第 2 輪送出後才到，留下可查核的過期結果，不得喚醒第 2 輪。若兩輪的訂閱都仍然有效，模型必須明確決定何時取消或結束舊輪。
4. 計時器到期先催辦或查詢。只有明確拒絕才走相應業務分支，是否需要補償取決於已經占用了哪些資源。
5. 至少測試正常、重複、延遲、亂序、服務重啟、同 ID 不同內容與跨區越權。每項都先寫出預期等待點、資料表狀態與允許的下一個動作。

這是設計練習。隨書的單次出單模型只有一輪，不能直接拿第 12 章固定的 `:1` 去處理多輪再保。請把第 7 章的照會關聯、第 9 章的本地交易和第 13 章的可靠傳遞放在一起思考。

---

<a id="checks"></a>

# 測試範圍與重現方法

本書範例使用 JDK 25、Gradle 9.3.1、Spring Boot 4.1.3、Flowable 8.0.0、Kafka 4.2.2 與 Keycloak 26.8.2。前端採用 Vue 3.5.47 和 Node.js 22.21.0。所有案件、人員、保額、期限、核保規則及保單號碼均為教學資料。

## 重現範例

請依各章指示選擇專案和身分模式。以下命令從 `code-examples` 下的對應專案根目錄執行。Kafka 版的 `verify` 需要 Docker 與 Compose，腳本會自行啟動專用 Broker（連接埠 `29092`），並在測試後移除。

| 專案 | 命令 | 涵蓋內容 |
|---|---|---|
| `nb-workflow-demo` | `./gradlew clean build` | 94 個 JUnit 案例，涵蓋 BPMN、DMN、CMMN、權限、交易、時間、訊息收件及出單 |
| `nb-microservices-rest` | `./gradlew clean bootJar`，再執行 `python3 lab.py verify` | 五個端對端情境，涵蓋正常出單、逾時重試、冪等、明確拒絕及權限 |
| `nb-microservices-kafka` | `./gradlew clean bootJar`，再執行 `python3 lab.py verify` | 十二個驗收情境，涵蓋待送、重複、延遲、交易回滾、DLT、重啟及補償 |

## 瀏覽器測試

三套專案都提供第 8 章與第 15 章所述的瀏覽器劇本，可用 `demo` 或 Keycloak 登入模式演練七個人員帳號、職務分離、跨區限制、決策紀錄與模擬出單。Keycloak 登入和文件平台服務帳號的操作方式見[附錄 E](#appendix-e)。

若已安裝 Google Chrome，可以使用下列命令。每套專案都要先在專案根目錄建置前端。

```bash
(cd ui && npm ci && npm run build)
```

**基礎專案**　依第 8 章或附錄 E 啟動工作台，在另一個終端機從專案根目錄執行下列命令。要驗證權杖更新，請先以 Keycloak 模式啟動，再依 E.14 加上 `CHECK_RENEWAL=1`。

```bash
(cd ui && PW_CHANNEL=chrome npm run test:e2e)
```

**REST 與 Kafka 專案**　先停止手動啟動的工作台。Kafka 版須依[附錄 F](#appendix-f) 啟動練習用 Broker（連接埠 `19092`）。兩套專案的 `browser-keycloak` 都需要 Keycloak。在各專案根目錄重新打包，再依序測試兩種模式。只練習模擬帳號時，執行前兩行即可。

```bash
./gradlew bootJar
PW_CHANNEL=chrome python3 lab.py browser-demo
PW_CHANNEL=chrome python3 lab.py browser-keycloak
```

## 校訂與實測結果

本次校訂補上第 10 章建置前端後重新打包的步驟，並在第 12 章分開說明兩種登入模式的案件資料，以及狀態查詢和正式回覆對流程的不同影響。

本次在獨立目錄重建三套專案，94 個 JUnit 案例、5 個 REST 情境、12 個 Kafka 情境及三套工作台在兩種登入模式下的 6 次瀏覽器測試均通過。第 15 章另以唯讀方式對帳，8 件流程中有 7 件出單，對應 7 個不同的要保書號。其餘 1 件未出單，保留額度已釋回。詳見[驗證摘要](驗證摘要.txt)。

## 驗證邊界

範例以 H2、本機單節點 Kafka、教學用 Keycloak Realm、模擬文件平台和模擬保單核心執行。測試可重現書中列出的流程與故障，不代表已驗證公司的正式資料庫、身分平台、Kafka 叢集、保單核心、負載、災難復原、核保規則或法規遵循。投入實際環境前，須以公司的資料、授權、容量和復原要求另行驗收。
