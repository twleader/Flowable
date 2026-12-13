# 附錄 E　Flowable 8 與 Keycloak 身分驗證及權限控管實戰

Ben 是核保員，也兼任主管。他以核保員身分核准一件兩千萬元的要保書。下一站正好要找主管。Keycloak 回答「Ben 有主管角色」，Flowable 也確實建立了主管任務。為什麼工作台要拒絕他？

因為公司問的其實是「**Ben 有沒有資格覆核這一件？**」登入系統知道他是誰，流程引擎知道目前等哪一站，業務系統才有這件要保書的簽核紀錄。本附錄用同一套程式把三份資訊接起來，最後透過測試送出一個應該被拒絕的請求。

- 想先操作，讀 E.1、E.4 至 E.6，再走[第 8 章](8.md)的多人演練。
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

[第 8 章的 `walkthrough`](8.md) 保留為單次命令列示範，不開放 HTTP，也不能和上述兩種模式混用。無 Profile 時不開工作台。`keycloak` 不會因登入服務失聯就改信模擬帳號。[WebMode](code-examples/nb-workflow-demo/src/main/java/com/example/insurance/nb/security/WebMode.java) 會在啟動時拒絕混用，兩種網頁模式都要求綁定 `127.0.0.1`。參考 [Spring Boot Profiles](https://docs.spring.io/spring-boot/reference/features/profiles.html)。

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

[第 7 章](7.md)的 [receipt.mjs](code-examples/nb-workflow-demo/scripts/receipt.mjs) 模擬獨立後端程式，使用 `docs-service` 自己的憑證。打開程式，沿著要求讀一次。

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

[回到目錄](README.md) · [附錄 F　Kafka 環境](f_kafka.md) · [第 7 章　文件平台](7.md) · [第 8 章　多人演練](8.md) · [附錄 A　建置與測試](a_gradle_spring_boot_4_1_x.md)
