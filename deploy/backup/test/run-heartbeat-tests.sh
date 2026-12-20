#!/usr/bin/env bash
# Dieu kien cua check viet trong nhay don va chay bang eval: bien (vd rc) duoc doc o do nen shellcheck
# khong thay (SC2034) va tuong nham la quen mo nhay (SC2016).
# shellcheck disable=SC2034,SC2016
# Dac ta chay duoc cua pis-heartbeat.sh (curl gia lap). Chay nhu run-tests.sh:
#   docker run --rm -v "${PWD}:/w" -w /w ubuntu:24.04 bash deploy/backup/test/run-heartbeat-tests.sh
set -u
SCRIPT="$(cd "$(dirname "$0")" && pwd)/../pis-heartbeat.sh"
pass=0; fail=0
T="$(mktemp -d)"; mkdir -p "$T/stubs"
cat > "$T/stubs/curl" <<'EOS'
#!/usr/bin/env bash
echo "$*" >> "$CURL_LOG"
if [[ " $* " == *" -w "* ]]; then printf '%s' "${APP_CODE:-200}"; [ "${APP_CODE:-200}" = 000 ] && exit 7; fi
exit 0
EOS
chmod +x "$T/stubs/curl"
export PATH="$T/stubs:$PATH" CURL_LOG="$T/curl.log" PIS_BACKUP_CONFIG="$T/backup.env"
check() { if eval "$2"; then pass=$((pass+1)); echo "  dat:  $1"; else fail=$((fail+1)); echo "  HONG: $1"; cat "$T/out" "$T/curl.log"; fi; }
cfg='HC_HEARTBEAT_URL=https://hc-ping.com/0f1e2d3c-4b5a-6978-8a9b-0c1d2e3f4a5b
HC_API_KEY=testkey'

echo "1. Chua co cau hinh: thoat 0, khong goi gi"
: > "$T/curl.log"; bash "$SCRIPT" ping > "$T/out" 2>&1; rc=$?
check "thoat 0, khong curl" '[ $rc = 0 ] && [ ! -s "$T/curl.log" ]'
echo "$cfg" > "$T/backup.env"

echo "2. App 200: ping heartbeat"
: > "$T/curl.log"; APP_CODE=200 bash "$SCRIPT" ping > "$T/out" 2>&1; rc=$?
check "ping dung URL" '[ $rc = 0 ] && grep -q "hc-ping.com/0f1e2d3c-4b5a-6978-8a9b-0c1d2e3f4a5b$" "$T/curl.log"'
check "hoi /actuator/health, khong phai GET /" 'grep -q "http://127.0.0.1:8080/actuator/health$" "$T/curl.log"'

echo "3. App tra 502: khong ping"
: > "$T/curl.log"; APP_CODE=502 bash "$SCRIPT" ping > "$T/out" 2>&1; rc=$?
check "khong goi hc-ping, thoat 0" '[ $rc = 0 ] && ! grep -q hc-ping "$T/curl.log" && grep -q "502" "$T/out"'

echo "3b. Health DOWN (503: CSDL hong hoac bo lap lich ket): khong ping"
: > "$T/curl.log"; APP_CODE=503 bash "$SCRIPT" ping > "$T/out" 2>&1; rc=$?
check "khong goi hc-ping, thoat 0" '[ $rc = 0 ] && ! grep -q hc-ping "$T/curl.log" && grep -q "503" "$T/out"'

echo "4. App khong ket noi duoc (000): khong ping"
: > "$T/curl.log"; APP_CODE=000 bash "$SCRIPT" ping > "$T/out" 2>&1; rc=$?
check "khong goi hc-ping, thoat 0" '[ $rc = 0 ] && ! grep -q hc-ping "$T/curl.log"'

echo "5. pause: POST dung API voi khoa"
: > "$T/curl.log"; bash "$SCRIPT" pause > "$T/out" 2>&1; rc=$?
check "POST /checks/<uuid>/pause co X-Api-Key" '[ $rc = 0 ] && grep -q -- "-X POST -H X-Api-Key: testkey https://healthchecks.io/api/v3/checks/0f1e2d3c-4b5a-6978-8a9b-0c1d2e3f4a5b/pause" "$T/curl.log"'

echo "6. pause khi URL khong ket thuc bang UUID: tu choi"
printf 'HC_HEARTBEAT_URL=https://hc-ping.com/abc/pis-heartbeat\nHC_API_KEY=k\n' > "$T/backup.env"
: > "$T/curl.log"; bash "$SCRIPT" pause > "$T/out" 2>&1; rc=$?
check "thoat khac 0, khong goi API" '[ $rc != 0 ] && [ ! -s "$T/curl.log" ]'

echo "7. Tham so sai"
echo "$cfg" > "$T/backup.env"; bash "$SCRIPT" xyz > "$T/out" 2>&1; rc=$?
check "thoat 2" '[ $rc = 2 ]'
echo; echo "KET QUA: $pass dat, $fail hong"; [ $fail = 0 ]
