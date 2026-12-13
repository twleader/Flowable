#!/bin/sh
# 本機實驗專用。三套範例共用同一個 Realm，機密留在使用者家目錄。
set -eu
cd "$(dirname "$0")/.."
umask 077
dir="$HOME/.config/nb-book-bff"
mkdir -p "$dir"
chmod 700 "$dir"
if [ ! -e "$dir/bff.properties" ] && [ ! -e "$dir/docs.properties" ]; then
    bff=$(openssl rand -hex 32)
    docs=$(openssl rand -hex 32)
    (set -C; printf 'NB_BFF_SECRET=%s\n' "$bff" > "$dir/bff.properties"
     printf 'DOCS_SECRET=%s\n' "$docs" > "$dir/docs.properties")
fi
for file in bff docs; do
    test -s "$dir/$file.properties" || { echo "請檢查 $dir 的教學機密檔" >&2; exit 1; }
    chmod 600 "$dir/$file.properties"
done
if [ "${1:-}" = "--standalone" ]; then
    : "${KC_HOME:?請指定全新解壓的 Keycloak 26.8.2 路徑}"
    test -x "$KC_HOME/bin/kc.sh"
    mkdir -p "$KC_HOME/data/import"
    target="$KC_HOME/data/import/nb-realm.json"
    if [ ! -e "$target" ]; then cp realm/nb-realm.json "$target"; fi
    cmp -s realm/nb-realm.json "$target" || { echo '請改用乾淨的 Keycloak 目錄' >&2; exit 1; }
    NB_BFF_SECRET=$(cut -d= -f2 "$dir/bff.properties")
    DOCS_SECRET=$(cut -d= -f2 "$dir/docs.properties")
    export NB_BFF_SECRET DOCS_SECRET
    exec "$KC_HOME/bin/kc.sh" start-dev --import-realm \
      --http-host=127.0.0.1 --http-port=8280 --hostname=http://localhost:8280
fi
if [ -n "$(docker compose ps -a -q keycloak)" ]; then
    docker compose start keycloak
else
    docker compose up -d keycloak
fi
for i in $(seq 1 90); do
    if curl -fsS --max-time 2 http://localhost:8280/realms/nb/.well-known/openid-configuration >/dev/null 2>&1; then
        echo 'Keycloak nb 已就緒'
        exit 0
    fi
    sleep 1
done
echo '請檢查 docker compose logs keycloak' >&2
exit 1
