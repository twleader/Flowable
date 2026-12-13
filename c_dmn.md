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

[回到目錄](README.md) · [附錄 B　BPMN 讀圖](b_bpmn.md) · [附錄 D　CMMN 個案管理](d_cmmn.md)
