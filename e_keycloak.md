# 附錄 E　Flowable 8 與 Keycloak 身分驗證及權限控管實戰

Ben 是核保員，也兼任主管。他以核保員身分核准一件兩千萬元的要保書。下一站正好要找主管。Keycloak 回答「Ben 有主管角色」，Flowable 也確實建立了主管任務。為什麼工作台要拒絕他？

因為公司問的其實是「**Ben 有沒有資格覆核這一件？**」登入系統知道他是誰，流程引擎知道目前等哪一站，業務系統才有這件要保書的簽核紀錄。本附錄用同一套程式把三份資訊接起來，最後親手送出一個應該被拒絕的要求。

- 想先操作，讀 E.1、E.4 至 E.6，再走[第 8 章](8.md)的多人演練。
- 想理解程式，先看 E.2、E.3 和 E.7 至 E.12。開著 [CaseDesk.java](code-examples/nb-workflow-demo/src/main/java/com/example/insurance/nb/security/CaseDesk.java) 對照每一項判斷。
- 已經有公司登入平台，先比較 E.5 的權杖設定與 E.8 的驗證條件，再看 E.13 至 E.15 的服務帳號、測試及上線前檢查。

## E.1 先選身分來源，兩種模式用同一套流程

從書稿目錄進入 `code-examples/nb-workflow-demo`。這個專案只有一份主流程 XML、一份 `NewBusinessWorkflow` 和一份工作台業務服務。Spring Boot 以 Profile 決定載入哪個身分來源。以下兩個指令**一次選一個**。

```bash
./gradlew bootRun --args='--spring.profiles.active=demo'
```

```bash
./gradlew bootRun --args='--spring.profiles.active=keycloak'
```

| 要比較的地方 | `demo` | `keycloak` |
|---|---|---|
| 怎麼切換人員 | 模擬帳號選單或 `X-Demo-User` | 由 Keycloak 登入，換人先登出 |
| 後端相信什麼 | 僅供本機練習的固定名單 | 經 Spring Security 驗證的 Access Token |
| 沒有身分 | 受保護的業務操作回 `401` | 不帶權杖就無法呼叫業務 API |
| 超過核決額度、跨區、自行覆核 | 依相同的業務條件拒絕 | 依相同的業務條件拒絕 |
| 文件平台怎麼送通知 | 模擬 `docs-service` | 使用 Client Credentials 取得服務權杖 |

只想驗證後端，可以先執行 `./gradlew test --tests '*ApiTest'`。測試會自行開啟隨機連接埠，不需要 Node.js、Docker 或已啟動的 Keycloak。要看網頁須先完成 E.4 的前端建置。

[第 8 章的 `walkthrough`](8.md) 保留為單次命令列示範，不開放 HTTP，也不能和上述兩種模式混用。無 Profile 時不開工作台。`keycloak` 不會因登入服務失聯就改信模擬帳號。[WebMode](code-examples/nb-workflow-demo/src/main/java/com/example/insurance/nb/security/WebMode.java) 會在啟動時拒絕混用，`demo` 另要求綁定 `127.0.0.1`。參考 [Spring Boot Profiles](https://docs.spring.io/spring-boot/reference/features/profiles.html)。

> 模擬帳號沒有密碼驗證，任何能連上這個模式的人都可以扮演主管。勿將它用於共用測試站、對外轉送或正式環境。本附錄的帳密、服務密鑰和案件全部是公開的教學資料。

## E.2 先分清 OAuth 2.0、OIDC、JWT 和 Keycloak

假設 Amy 在瀏覽器開啟工作台。她需要登入一次，又希望工作台在後續呼叫 API 時能證明身分。以下四個名稱分別出現在這件事的不同位置。

| 名稱 | 本例扮演的角色 | 從哪裡看得到 |
|---|---|---|
| OAuth 2.0 | 定義用戶端如何取得授權，拿存取權杖使用受保護的資源 | 工作台向權杖端點換取 Access Token |
| OpenID Connect，簡稱 OIDC | 在 OAuth 2.0 上加入登入與使用者身分資訊 | 工作台要求 `openid`，登入後取得 ID Token |
| JSON Web Token，簡稱 JWT | 用來承載一組聲明的格式，本例由伺服器簽章 | API 驗證簽章後讀取 `iss`、`sub`、`aud` 等欄位 |
| Keycloak | 實作登入、角色管理及權杖核發的伺服器 | `nb` Realm 的登入頁、公鑰與權杖端點 |

這裡的「用戶端」（Client）是向 Keycloak 申請權杖的程式，例如 `nb-desk`。Amy 是使用該程式的人。API 扮演資源伺服器（Resource Server），要驗證呼叫者帶來的權杖。Flowable 8 以 Java 引擎嵌入這個 API 所在的 Spring Boot 應用程式，不必替每位 Keycloak 使用者另建一份 Flowable 密碼。

### 登入後，為何會看到好幾種權杖？

| 權杖 | 應交給誰 | 本例的用途 |
|---|---|---|
| ID Token | 發起登入的 OIDC 用戶端 | 讓工作台取得此次登入的身分資訊，不能拿來呼叫新契約 API |
| Access Token | 指定受眾的資源伺服器 | 透過 `Authorization: Bearer …` 送到 `nb-api` |
| Refresh Token | 授權伺服器的權杖端點 | 由瀏覽器套件依登入狀態更新權杖，不交給業務 API |

OAuth 2.0 並未規定每一枚存取權杖都是 JWT。本書明確採用簽章 JWT。簽章可驗證來源及完整性，內容仍可被讀取。別把告知事項、病歷或保戶個資裝進去，也不要把真實權杖貼到公開解碼網站。延伸閱讀可參考 [OIDC Core](https://openid.net/specs/openid-connect-core-1_0.html)、[JWT 規格](https://www.rfc-editor.org/rfc/rfc7519.html) 及 [Keycloak 的 OIDC 端點](https://www.keycloak.org/securing-apps/oidc-layers)。

## E.3 從登入畫面追到流程引擎

![圖 E-1　Vue 3、Keycloak 與新契約 API 的授權碼流程](figures/e02-oidc.svg)

1. 工作台產生一次性的隨機值 `code_verifier`，以 SHA-256 摘要導出 `code_challenge`，把後者放進授權請求。Keycloak 顯示登入頁。密碼只送到登入服務。
2. 驗證成功後，瀏覽器回到事先登記的工作台網址，帶回短效授權碼。OIDC 用戶端也處理登入要求和回覆的對應，避免接錯別次登入。
3. 取得授權碼的工作台使用原本的 `code_verifier` 換權杖。Keycloak 計算摘要比對先前記錄的值。只攔到授權碼的人缺少這個值，無法照常完成兌換。這就是 PKCE 在這一步解決的問題。
4. 工作台用 Access Token 呼叫 API。後端取得信任的公開金鑰集合（JWKS）驗章，金鑰可快取。一次核決不必要求同仁重新輸入密碼。
5. 身分驗證通過後，還要檢查角色、分區、任務與案件紀錄。業務條件都成立，才由 Java 服務呼叫 Flowable。

瀏覽器下載得到的 JavaScript 無法保管所有人共用的 Client Secret。因此工作台使用公開用戶端（Public Client）與授權碼流程，強制 PKCE S256。瀏覽器若遭惡意指令碼控制，PKCE 無法替代前端安全防護。可參考 [OAuth 2.0 安全最佳實務](https://www.rfc-editor.org/rfc/rfc9700.html) 與 [Keycloak JavaScript 介面](https://www.keycloak.org/securing-apps/javascript-adapter)。

## E.4 建置工作台與啟動本機 Keycloak

下列指令使用 macOS 或 Linux，從同一個 Gradle 專案根目錄執行。Windows 可改用 `gradlew.bat`、`kc.bat` 並依序切換目錄。先確認 JDK 25、Node.js 和 npm。實測版本為 Temurin 25.0.3、Node.js 22.21.0、npm 11.19.1。前端版號由 [package.json](code-examples/nb-workflow-demo/ui/package.json) 和隨附的 lockfile 固定。

```bash
java -version
node --version
npm --version
(cd ui && npm ci && npm run build)
```

這一步把 Vue 3.5.47 與 `keycloak-js` 26.2.5 打包到 `ui/dist`。Gradle 的 `processResources` 在下次建置時複製成靜態資源。Keycloak 伺服器和 JavaScript 套件各自發版，兩者的修補版號不同。工作台與業務 API 共用 `http://127.0.0.1:8181`，不須另開 Vite 開發伺服器。

### 方式 A　用 Docker Compose

確認 Docker 引擎已啟動。讀取 [compose.yml](code-examples/nb-workflow-demo/compose.yml)，確認只將容器的 8080 對應到本機的 8180。第一次需下載映像檔。

```bash
docker compose config --quiet
docker compose up -d keycloak
docker compose logs -f keycloak
```

看到 Realm 匯入及啟動完成後，用 Ctrl+C 離開日誌追蹤，容器仍在背景。`--import-realm` 會讀取 `/opt/keycloak/data/import` 下的 JSON。已存在的同名 Realm 會略過，單純重啟不會更新使用者。此 Compose 未配置持久化資料卷，`docker compose down` 會移除本練習的容器與容器內資料。只在確定不需保留本次練習異動時使用。參考 [Keycloak Docker 入門](https://www.keycloak.org/getting-started/getting-started-docker) 與[啟動時匯入規則](https://www.keycloak.org/server/importExport)。

**怎麼知道登入服務真的可以用了？**　容器剛顯示 Running 時，Keycloak 可能還在建表及匯入帳號。等日誌出現 `Realm 'nb' imported` 和伺服器啟動訊息，接著用本節下方的探索端點核對 `issuer`。本機實測的映像檔為 `quay.io/keycloak/keycloak:26.8.2`，內含自己的 OpenJDK 21。Spring Boot、Flowable 與 Gradle 照常使用主機的 JDK 25。

**隔天如何接著練習？**　在專案目錄用 `docker compose stop keycloak` 暫停，回來後使用 `docker compose start keycloak`。本次重啟同一個容器時，日誌顯示 `Realm 'nb' already exists. Import skipped`，原有帳號仍能登入。這只保留了 Keycloak 容器的資料。新契約案件在另一個 Spring Boot 行程的記憶體資料庫中，重啟後端仍會清空案件。

### 方式 B　直接用 JDK 25 執行

沒有 Docker 時，可用 [Maven Central 的 Keycloak 26.8.2 發行套件](https://repo.maven.apache.org/maven2/org/keycloak/keycloak-quarkus-dist/26.8.2/) 的 `keycloak-quarkus-dist-26.8.2.tar.gz`。以下假設已解壓至專用的全新目錄。請按解壓位置修改第一行。兩種方式只啟動一個，避免占用同一個連接埠。

```bash
KC_HOME="$HOME/keycloak-26.8.2"
mkdir -p "$KC_HOME/data/import"
cp realm/nb-realm.json "$KC_HOME/data/import/"
"$KC_HOME/bin/kc.sh" start-dev --import-realm \
  --http-host=127.0.0.1 --http-port=8180 --hostname=http://127.0.0.1:8180
```

直接啟動的版本會保留自己目錄裡的開發用資料。需要重新匯入時請使用全新的練習目錄，避免覆蓋既有設定。練習結束可用 Ctrl+C 停止。兩種方式都使用 `start-dev`，只適合隔離的本機環境。

### 先驗證 Realm，再啟動應用程式

在另一個終端機，從專案根目錄執行。

```bash
curl -fsS http://127.0.0.1:8180/realms/nb/.well-known/openid-configuration
./gradlew bootRun --args='--spring.profiles.active=keycloak'
```

第一行要看到 `issuer` 為 `http://127.0.0.1:8180/realms/nb`，以及 `authorization_endpoint`、`token_endpoint`、`jwks_uri`。第二行保持執行。開啟 `http://127.0.0.1:8181/`，應前往 Keycloak 的登入頁。不要自行把 `127.0.0.1` 改寫為 `localhost`。這兩個主機名稱對瀏覽器來源、重新導向網址及發行者比對有不同意義。

## E.5 讀懂匯入檔，才能與公司的設定對接

打開 [nb-realm.json](code-examples/nb-workflow-demo/realm/nb-realm.json)。Realm 可以想成有自己帳號、角色與登入設定的管理範圍。本書建一個 `nb`，裡面有三個 Client。使用匯入檔即可完成練習，無須額外建立管理員帳號。

| Client ID | 代表哪個程式 | 重要設定 |
|---|---|---|
| `nb-desk` | Vue 3 工作台 | 公開用戶端、Standard Flow、PKCE S256。關閉 Implicit Flow 和 Direct Access Grants |
| `nb-api` | Spring Boot 的受保護 API | 持有應用角色，作為 Access Token 的受眾，不需要互動式登入 |
| `docs-service` | 第 7 章的文件平台 | 機密用戶端、啟用 Service Accounts、關閉互動登入，只有收件角色 |

若要在獨立練習區手動建出相同效果，按依賴順序核對下列設定。已經匯入的讀者可直接在 JSON 對照粗體標示的欄位，其中 `roles.client` 指 `roles` 底下的 `client`。

1. **roles.client**　先建立 `nb-api` 及八個 Client Roles。人員角色有 `submit`、`ops`、`med`、`fin`、`uw`、`chief`、`audit`。服務角色只有 `receive`。
2. **groups**　建立 `north`、`south`。使用者加入其中一區。教學模型規定每人只屬一區。角色在使用者的 Client Role Mapping 另行授予。
3. **redirectUris 與 webOrigins**　工作台的合法回呼和登出回呼都精確設為 `http://127.0.0.1:8181/`。Web Origins 設為 `http://127.0.0.1:8181`，末尾沒有斜線。避免以全域萬用字元解決回呼錯誤。
4. **protocolMappers**　替 `nb-desk` 和 `docs-service` 各加一個 Audience Mapper，將 `nb-api` 放入存取權杖受眾。工作台另加 Group Membership Mapper，保留完整路徑，將結果存入 `branches`。兩個 Mapper 都不需要把這些欄位加到 ID Token。
5. **defaultClientScopes**　工作台使用 `basic`、`roles` 和 `profile`。檢查 `sub`、`resource_access` 與顯示用帳號是否存在。本例關閉 `fullScopeAllowed`，在 `clientScopeMappings` 指定工作台最多可帶出七個人員角色，文件平台只可帶出 `receive`。這是用戶端的角色上限，還要與該使用者或服務帳號獲授予的角色取交集。例如 Amy 只得到 `submit`、`ops`，不會得到其餘五個角色。
6. **serviceAccountClientId**　將文件平台的服務帳號連到 `docs-service`，只授予 `nb-api` 的 `receive`。若只建立角色，忘了指派給服務帳號，取得權杖仍可能在收件時得到 `403`。

角色預設會依 Realm 或 Client 分別出現在不同聲明。確認自家公司是否使用自訂 Mapper。參考 [Keycloak Server Administration Guide](https://www.keycloak.org/docs/latest/server_admin/index.html) 的 Client Roles、Audience、Client Scopes 及 Service Accounts 說明。

## E.6 建立一份可重播的授權名單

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

## E.8 API 如何驗證一枚 Access Token？

以下是為解說而縮短的聲明範例。數值與識別碼都是虛構的，不能拿去呼叫 API。`typ` 在這裡指權杖內容的欄位，與 JOSE 標頭的 `typ` 分開看。

```json
{
  "iss": "http://127.0.0.1:8180/realms/nb",
  "sub": "44444444-1111-4222-8333-000000000002",
  "aud": ["nb-api"],
  "azp": "nb-desk",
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
| `exp` 是否存在 | 額外的 `contract` 驗證器 | 缺少本服務要求的到期時間 |
| `aud` | 必須包含 `nb-api` | 這枚權杖沒有發給新契約 API |
| `azp` | 限定 `nb-desk` 或 `docs-service` | 取得權杖的用戶端不在允許清單 |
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

這裡假定單一 Realm 和 UUID 形式的 `sub`，所以移除連字號可無損地存入原本 `Actor` 的英數欄位。使用者名稱只用來顯示。分區的規則則是「必須恰好有一個可辨識的分區」。缺少、同時出現兩區，或出現未知區域，一律拒絕。企業若另有專案等非分區群組，應配置專屬群組路徑或 Mapper，不宜直接取陣列第一項。

**小實驗**　Dan 的權杖有 `uw`，呼叫 `GET /api/tasks` 可成功，結果卻不含北區案件。若有人只看 HTTP 狀態就把 `200` 當成所有案件皆可見，會漏掉這一層。測試須一併核對清單內容，並直接嘗試提交北區任務。

## E.10 誰可以啟動哪一個流程？

假設開放 `POST /processes/{key}/start`，由瀏覽器傳入流程鍵和變數。即使限制只有受理人員能呼叫，仍得逐一回答，他能啟動哪些鍵？能否傳入 `chiefResult=APPROVED`？能否自行指定 `route=STP`？

本書把這層選擇留在伺服器。`POST /api/cases` 只接受以下形狀的本文。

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

先確認是人員與受理角色，再呼叫固定的 `nbMasterProcess`。`nb_case` 記錄編號與分流，`nb_scope` 另存進件當時的金額、分區和操作者。外層 `@Transactional` 使兩份資料與嵌入式 Flowable 一起提交。權限檢查失敗時根本不會啟動流程。若寫入範圍資料時才失敗，整筆本地交易也要回滾。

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

工作台在 `GET /api/tasks` 回傳每列的 `id`、`taskId`、`step` 和 `choices`。例如一千兩百萬元的普通人工件，Ben 得到 `ESCALATE`、`NEED_DOCS`、`REJECTED`。他若自行傳入 `APPROVED`，額度檢查回 `403`。若選擇送主管，新的主管待辦也不能由 Ben 完成。

檢查職務分離時使用[業務服務](code-examples/nb-workflow-demo/src/main/java/com/example/insurance/nb/NewBusinessWorkflow.java)內的查詢。條件中沒有「最後一次」。

```sql
select count(*) from nb_decision
where process_id=? and step='review' and actor=?
```

第一次核保由 Ben 要求補件，第二次由 Gina 同意。主管候選人仍然不能包含 Ben，因為他參加了第一輪。看到零筆核保紀錄只能說「沒查到此人簽過」，尚須核對歷史是否完整。正式資料遷移時若舊紀錄缺漏，應先隔離案件再核對，避免讓資料缺口產生授權。

**關於預先認領**　本書採短交易，不提供把工作鎖在某人名下一整天的 API。若公司需要先認領，應另訂認領、退回、轉派和提交規則。提交時要核對現在的負責人與目前有效的權限。主管轉派也要記錄原負責人、目標人員、執行者及原因。工作清單的逐案查詢適合小型教材，正式大量待辦須改成具分區條件、分頁與適當索引的查詢，寫入時仍要重查。

## E.12 Vue 3 工作台如何切換模式？

先看 [main.js](code-examples/nb-workflow-demo/ui/src/main.js)，再看 [App.vue](code-examples/nb-workflow-demo/ui/src/App.vue)。前端先向同一台主機讀取 `GET /mode`，只接受兩個已知值。在 `keycloak` 時才初始化登入，無法辨識模式或初始化失敗時停止操作。

```javascript
kc = new Keycloak({ url: 'http://127.0.0.1:8180', realm: 'nb', clientId: 'nb-desk' })
const signedIn = await kc.init({
  onLoad: 'login-required', flow: 'standard', pkceMethod: 'S256',
  checkLoginIframe: false, redirectUri
})
```

每次呼叫業務 API 前，`kc.updateToken(30)` 會視剩餘效期嘗試更新權杖。成功後把 `kc.token` 放在 Authorization 標頭，權杖只保留在記憶體。範例關閉登入狀態 iframe，因此不能靠它立即偵測另一個分頁已登出。更新失敗須重新登入。若查不到送件結果，先確認案件是否已成立，不要在登入後自動重送決定。

| 端點 | 允許的操作 | 正常回應 |
|---|---|---|
| `GET /mode` | 讀取本機目前的工作台模式，不含使用者資料 | `200` |
| `GET /api/me` | 取得自己的教學帳號、區域及權限 | `200` |
| `POST /api/cases` | 受理人員進件 | `201` 與流程實例 ID |
| `GET /api/cases` | 受理人員查同區、自己送出的案件 | `200` 與清單 |
| `GET /api/tasks` | 依登入人員篩選可處理待辦 | `200`，允許空清單 |
| `POST /api/cases/{id}/tasks/{taskId}/decisions` | 傳送如 `{"choice":"ESCALATE"}` 的決定 | `204`，沒有回應本文 |
| `GET /api/cases/{id}/audit` | 稽核人員查同區個案紀錄 | `200` |
| `POST /api/receipts` | 限文件平台服務帳號 | `202` 與套用狀態 |

Vue 依回傳的 `choices` 決定呈現哪些按鈕。請把畫面想成使用說明，後端仍要獨立執行授權。API 使用無狀態的標頭驗證，不以瀏覽器自動帶上的登入 Cookie 驗證業務操作。這是本例停用 API 的 CSRF 檢查的前提。若改為 Session、Cookie 或其他自動附帶憑證的架構，須重新設計 [Spring Security CSRF 防護](https://docs.spring.io/spring-security/reference/servlet/exploits/csrf.html)。Keycloak 自己維護的登入 Cookie 和業務 API 的身分來源是不同問題。

## E.13 文件平台為什麼不能用 Amy 的帳號？

Amy 離職後，保戶上傳的文件仍須送達。若平台共用 Amy 的帳密，公司很難分辨是 Amy 人工確認、程式通知，還是有人借用了她的身分。

[第 7 章](7.md)的 [receipt.mjs](code-examples/nb-workflow-demo/scripts/receipt.mjs) 模擬獨立後端程式，使用 `docs-service` 自己的憑證。打開程式，沿著要求讀一次。

1. 文件平台向 `/realms/nb/protocol/openid-connect/token` 送出 `grant_type=client_credentials`，以 HTTP Basic 提供本機教學用戶端的識別與密鑰。Basic 的編碼不提供加密，正式服務須走 HTTPS。
2. Keycloak 根據服務帳號授權核發 Access Token。它的 `azp` 是 `docs-service`，受眾包含 `nb-api`，角色為 `receive`。
3. `KeycloakSecurity.convert` 把服務帳號可使用的能力限在 `receive`。即使權杖又帶了 `submit` 也不會轉成進件權。反過來，人員用戶端拿到 `receive` 也不會變成文件平台。
4. `DeskApi.receive` 再檢查機器身分與角色，驗證事件編號、照會參照，再交給 `ReceiptLab` 存入 inbox。這一步沒有任何人工核保決定。

從專案根目錄執行 `node scripts/receipt.mjs`。同一通知送兩次會收到兩次 `202 PENDING`。真正走到 `APPLIED` 的條件請看第 7.6 節。若把角色改成 `submit`，平台也不應有權送件。

本書刻意把服務身分的允許清單與人員分開。程式依據受信任的 `azp` 和角色辨識服務，用戶端的設定也是這份約定的一部分。`docs-service` 只開放服務帳號流程。若公司允許同一個 Client 同時發人員和機器權杖，就要另外定義可驗證的主體條件或拆成不同 Client。

本機 Realm 的公開測試密鑰只存在於匯入檔與後端練習程式，不會編進 Vue 工作台。部署到企業環境時，應移除範例預設密鑰，改由受控的機密管理服務提供，並訂定輪替與停用程序。

## E.14 驗證要分三層，失敗時才知道往哪裡查

### 第一層　不開 Keycloak，跑兩套相同行為

```bash
./gradlew test --tests '*DemoApiTest' --tests '*KeycloakApiTest'
```

[DeskContract](code-examples/nb-workflow-demo/src/test/java/com/example/insurance/nb/security/DeskContract.java) 包含六項共用行為。兩個子類別各執行一次。每一項都透過 HTTP 進入同一個後端，測試再從引擎與資料表檢查副作用。

| 案例 | 預期看到的證據 |
|---|---|
| 進件授權、冒填身分、重複編號 | 被拒絕後案件數仍為零，合法重送只有一個實例 |
| 候選群組、跨區、過期任務 | 未授權者查不到也不能送出，原任務仍未被認領 |
| 一千萬元與多一元 | 前者能直接進出單，後者要另一位主管，覆核前工作數為零 |
| 雙軌、換人複審、查核與出單 | 首輪核保員不能覆核，六筆決定，只有一筆模擬保單 |
| 文件服務的權限邊界 | 重複通知只存一列，換照會參照被拒，不能啟動新契約 |
| 先通知再建立訂閱 | 重送只喚醒一次，`verify` 的任務 ID 不變 |

[DemoApiTest](code-examples/nb-workflow-demo/src/test/java/com/example/insurance/nb/security/DemoApiTest.java) 另驗證未知帳號和模式限制，共八項。[KeycloakApiTest](code-examples/nb-workflow-demo/src/test/java/com/example/insurance/nb/security/KeycloakApiTest.java) 在本機產生暫用 RSA 金鑰與公開金鑰端點，送出自行簽署的 JWT。投遞錯誤簽章、受眾、發行者、用戶端、時效與種類，或只帶模擬身分，都必須被拒絕。含角色來源與多分區測試，共十五項。

這一層能檢查驗章、轉換和業務授權，但沒有執行 Keycloak 的登入頁、Realm 匯入或 PKCE。下一層才抓得到回呼網址打錯和 Mapper 漏設。

### 第二層　實際登入，重做第 8 章

先建置 Vue，啟動 Keycloak 及 `keycloak` 模式後端。另開終端機執行下列指令。機器已有 Google Chrome 可改用第 8.5 節的指令。

```bash
cd ui
npx playwright install chromium
npm run test:e2e
```

[desk.spec.js](code-examples/nb-workflow-demo/ui/tests/desk.spec.js) 開啟七個獨立的瀏覽器環境，用實際帳號登入。核對輸出的 `執行模式 keycloak`，以及最後的 `1 passed`。測試直接以登入身分向 API 重送畫面沒有提供的操作。如果只靠隱藏按鈕，這裡就會失敗。測試也檢查稽核頁的決定筆數、不同操作者、模擬保單與登出。可換成 `demo` 再執行一次比較兩條路。

**加做一次換人複審**　另建一件兩千萬元的案件，依第 8.5 節做到 Amy 確認收訖。第二輪改由 Gina 核准，再換 Ben 查看主管待辦。Ben 只參與第一輪，依然不能覆核。換 Cara 完成後，請 Helen 核對兩次核保和一次主管覆核的操作者，應看到三個不同的識別碼。這項額外演練可檢查系統是否只比對最後一位核保員。

### 第三層　服務帳號與設定隔離

從專案根目錄執行 `node scripts/receipt.mjs`。再用 E.7 節的反例確認模擬帳號不能混入 Keycloak。最後停止工作台，執行 `./gradlew clean build`，應有 90 項 JUnit 通過。瀏覽器及服務帳號腳本另外驗收，不計入這個數量。

### 按症狀查，不要先放寬權限

| 現象 | 先看哪裡 | 預期的修法 |
|---|---|---|
| 首頁沒有工作台，API 卻正常 | `ui/dist/index.html`、JAR 的 `static` | 建置前端後重新執行 Gradle |
| Keycloak 顯示回呼網址無效 | 瀏覽器主機、連接埠、末尾斜線與 Client 設定 | 統一使用 `http://127.0.0.1:8181/` |
| 更改匯入檔卻沒有效果 | 日誌中是否略過已存在的 Realm | 在專用練習環境重新匯入乾淨副本 |
| `400` | JSON 欄位或決定代碼 | 移除角色、任意變數等多餘欄位，依 `choices` 送出 |
| `401` | 是否帶了 Access Token，`iss`、`aud`、簽章、效期、用戶端 | 核對發行與驗證設定。不要停用驗章 |
| `403` | Client Role、分區、限額、是否曾核保 | 先查當事人和案件的關係，必要時換另一位合法執行者 |
| `409` | 編號重複、舊待辦、補件到期或事件衝突 | 重查案件與歷史，先確認上次操作有沒有成功 |
| `200` 但待辦是空的 | 尚在會審、已換輪次、分區不同或職務分離 | 對照真正的活動節點和操作者 |
| 公鑰端點無法連線 | Keycloak 是否可達、金鑰快取與更新日誌 | 復原受信任的公鑰來源。已快取的金鑰有時仍可用，不得切換為模擬身分 |

## E.15 從本機實驗到公司系統，還差什麼？

把問題改成「Ben 在上午十點被撤銷主管職務，他九點五十九分取得的權杖還能不能用？」答案要看授權資訊的時效。這個 Realm 的存取權杖有效期設為 300 秒，API 在本機驗章。已簽發的 JWT 可能在角色被撤銷後的一段時間內仍通過驗證。登入站登出也不代表所有 API 立刻知道該權杖已失效。

因此，主管覆核等高影響操作應先訂出撤權最晚多久要生效，再選擇對應方法。短效權杖能縮短撤權延遲。需要立即生效時，可在核決前查核目前的人員授權資料，或評估線上權杖狀態檢查及撤銷機制。若來源無法查詢，明訂暫停核決的處理方式。請另外測量延遲、快取失效與中斷時的行為。

| 上線前的問題 | 本例做到哪裡 | 公司還要補哪些證據 |
|---|---|---|
| 能否錯把模擬設定帶上線？ | 互斥 Profile、模擬站只綁本機 | 部署流程禁用模擬模式，移除測試 Realm、公開帳密及替身 |
| 同一人有兩個帳號怎麼辦？ | 單一發行者、每人一個 `sub` | 對映唯一員工識別，核對代理、調職、停權和再任用 |
| 同一部門所有商品都能核保嗎？ | 兩區、單一商品、單一核准額度 | 商品、幣別、累計保額、授權期間與核決規則版本 |
| 案件進件後能否修改保額？ | 依進件原值，沒有變更入口 | 變更版次、重新分流、作廢過期意見與重新簽核 |
| 誰能操作管理功能？ | 稽核唯讀，沒有流程管理 API | 區隔平台管理、業務覆核與事故處置，敏感操作留存核准紀錄 |
| 如何追查一次越權嘗試？ | 交易中保留成功進件與決定 | 另留拒絕與角色異動紀錄，管制查閱、保存及完整性 |
| 環境和失效情境是否可靠？ | 單機、開發登入站、H2 與模擬核心 | TLS、金鑰輪替、登入站備援、持久化、多人競爭與錯誤復原 |

**最後一題**　Ben 在第一輪要求補件後調到另一區。Gina 接手第二輪並建議核准。幾天後 Ben 調回原區，也取得主管權限。他現在能否覆核？依本書規則，仍然不能。一次正確的登入、目前的主管角色和新的分區資料，都不會抹去他曾經參與核保的事實。

第 10 章與第 11～15 章各自附相同的教學 Realm。若前面已經啟動本機 Keycloak，可直接沿用。微服務專案使用 `python3 lab.py keycloak`，啟動腳本會讓流程服務使用 `keycloak` Profile。這兩套專案用檔案資料庫，重新啟動同模式會保留案件。

[回到目錄](README.md) · [附錄 F　Kafka 環境](f_kafka.md) · [第 3 章　核決權限](3.md) · [第 7 章　文件平台](7.md) · [第 8 章　多人演練](8.md) · [附錄 A　建置與測試](a_gradle_spring_boot_4_1_x.md)
