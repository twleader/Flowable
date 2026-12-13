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

[回到目錄](README.md) · [第 11 章　第一筆訊息](11.md) · [第 15 章　故障演練](15.md) · [附錄 G　設計模式與名詞](g_patterns.md)
