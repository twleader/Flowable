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

[回到目錄](README.md) · [附錄 C　DMN 決策建模](c_dmn.md) · [第 7 章　訊息關聯](7.md) · [第 8 章　完整示範](8.md) · [附錄 E　Keycloak 整合](e_keycloak.md)
