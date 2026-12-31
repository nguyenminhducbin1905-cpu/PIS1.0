#!/usr/bin/env bash
# Kiem tra ~/pis/app.env va ~/pis/worker.env cua ban that TRUOC khi phat hanh (remote-release.sh goi; test:
# deploy/test/run-app-env-tests.sh). worker.env khong bat buoc phai co, tru khi app.env bat nut Hoi Claude.
#     bash check-app-env.sh <duong dan app.env> <duong dan worker.env>
# Thoat 0 neu du dieu kien; thoat 1 va liet ke TEN bien loi. KHONG BAO GIO in gia tri (file chua bi mat).
# Luat (SRS R12, muc Kenh gui): ban that bat buoc gui qua Telegram. Che do "log" chi danh cho dev va test:
# o ban that no ghi nhac la "Da gui" ma khong ai nhan, dung loi im lang ma R12 cam.
set -euo pipefail

FILE="${1:?Thieu duong dan app.env}"
WORKER_FILE="${2:?Thieu duong dan worker.env}"
REQUIRED=(POSTGRES_DB POSTGRES_USER POSTGRES_PASSWORD APP_ADMIN_USERNAME APP_ADMIN_PASSWORD APP_JWT_SECRET
          APP_NOTIFY_SENDER APP_TELEGRAM_BOT_TOKEN APP_TELEGRAM_CHAT_ID)
problems=()

[ -r "$FILE" ] || { echo "LOI: khong doc duoc $FILE" >&2; exit 1; }

if grep -q $'\r' "$FILE"; then
    problems+=("app.env co ky tu xuong dong kieu Windows (CRLF), gia tri se dinh ky tu \\r. Sua: sed -i 's/\\r\$//' app.env")
fi

# Gia tri cua mot bien (dong dau tien "TEN=...") trong app.env, hoac trong file $2; rong neu khong co. Chi dung de kiem,
# khong in ra.
value_of() {
    sed -n "s/^$1=//p" "${2:-$FILE}" | head -n 1
}

# Bao loi neu bien xuat hien hon mot lan; tra 0 khi khong lap. Docker lay dong SAU CUNG, khong bao loi: hai dong khac
# nhau la loi im lang.
check_single() {
    local count
    count="$(grep -c "^$1=" "$FILE" || true)"
    if [ "$count" -gt 1 ]; then
        problems+=("$1 xuat hien $count lan (chi giu mot dong)")
        return 1
    fi
}

for key in "${REQUIRED[@]}"; do
    if check_single "$key" && [ -z "$(value_of "$key")" ]; then
        problems+=("thieu $key hoac de trong")
    fi
done

# Xoa toan bo (SRS D7, D12): ban that chi bat tam roi tat. Phat hanh khi bien con bat la quen tat, nen tu choi. Chi
# chap nhan khong co dong, de trong, hoac dung chu false (Spring con hieu true/yes/on/1 la bat).
check_single APP_DATA_WIPE_ENABLED || true
check_single APP_INSTANCE_NAME || true
wipe="$(value_of APP_DATA_WIPE_ENABLED)"
if [ -n "$wipe" ] && [ "$wipe" != "false" ]; then
    problems+=("APP_DATA_WIPE_ENABLED dang bat: bo dong do (hoac dat false) roi moi phat hanh (SRS D12)")
fi

sender="$(value_of APP_NOTIFY_SENDER)"
if [ -n "$sender" ] && [ "$sender" != "telegram" ]; then
    problems+=("APP_NOTIFY_SENDER phai la telegram o ban that (\"log\" chi cho dev va test)")
fi
TOKEN_FORMAT='^[0-9]+:[A-Za-z0-9_-]+$'
token="$(value_of APP_TELEGRAM_BOT_TOKEN)"
if [ -n "$token" ] && ! [[ "$token" =~ $TOKEN_FORMAT ]]; then
    problems+=("APP_TELEGRAM_BOT_TOKEN sai dinh dang (dang dung: so:chuoi, khong dau nhay, khong khoang trang)")
fi
chat_id="$(value_of APP_TELEGRAM_CHAT_ID)"
if [ -n "$chat_id" ] && ! [[ "$chat_id" =~ ^-?[0-9]+$ ]]; then
    problems+=("APP_TELEGRAM_CHAT_ID phai la so (khong dau nhay, khong khoang trang)")
fi

# Nhom co bot Claude (SRS TG8). Cung luat voi TelegramGroup.java: sai thi app khong khoi dong, nen bao truoc o day.
check_single APP_TELEGRAM_GROUP_ID || true
check_single APP_TELEGRAM_CLAUDE_BOT_TOKEN || true
group="$(value_of APP_TELEGRAM_GROUP_ID)"
claude_bot="$(value_of APP_TELEGRAM_CLAUDE_BOT_TOKEN)"
if [ -n "$group$claude_bot" ]; then
    if [ -z "$group" ] || [ -z "$claude_bot" ]; then
        problems+=("APP_TELEGRAM_GROUP_ID va APP_TELEGRAM_CLAUDE_BOT_TOKEN phai co cung nhau (README, muc Nhom co bot Claude)")
    fi
    if [ -n "$group" ] && ! [[ "$group" =~ ^-[0-9]+$ ]]; then
        problems+=("APP_TELEGRAM_GROUP_ID phai la so cua nhom, bat dau bang dau tru (khong dau nhay, khong khoang trang)")
    fi
    if [ -n "$claude_bot" ] && ! [[ "$claude_bot" =~ $TOKEN_FORMAT ]]; then
        problems+=("APP_TELEGRAM_CLAUDE_BOT_TOKEN sai dinh dang (dang dung: so:chuoi, khong dau nhay, khong khoang trang)")
    fi
    if [ -n "$claude_bot" ] && [ "$claude_bot" = "$token" ]; then
        problems+=("APP_TELEGRAM_CLAUDE_BOT_TOKEN phai la mot bot khac bot PIS")
    fi
    if [[ "$chat_id" == -* ]]; then
        problems+=("dung nhom thi APP_TELEGRAM_CHAT_ID phai la so tai khoan cua chu, khong phai so cua nhom")
    fi
fi

# Nut Hoi Claude (SRS H9): khoa chi nam trong worker.env, file do chi chua khoa, va da bat nut thi phai co khoa.
check_single APP_CLAUDE_ENABLED || true
claude="$(value_of APP_CLAUDE_ENABLED)"
if [ -n "$claude" ] && [ "$claude" != "false" ] && [ "$claude" != "true" ]; then
    problems+=("APP_CLAUDE_ENABLED chi nhan true hoac false")
fi
if grep -q '^ANTHROPIC_API_KEY=' "$FILE"; then
    problems+=("ANTHROPIC_API_KEY khong duoc nam trong app.env: chuyen sang worker.env")
fi
key=""
if [ -e "$WORKER_FILE" ]; then
    if grep -vE '^(#.*|ANTHROPIC_API_KEY=[^[:space:]]*)?$' "$WORKER_FILE" | grep -q .; then
        problems+=("worker.env chi duoc co dung mot dong ANTHROPIC_API_KEY=..., khong khoang trang, khong bien khac, khong CRLF")
    fi
    if [ "$(grep -c '^ANTHROPIC_API_KEY=' "$WORKER_FILE" || true)" -gt 1 ]; then
        problems+=("ANTHROPIC_API_KEY xuat hien nhieu lan trong worker.env (chi giu mot dong)")
    fi
    key="$(value_of ANTHROPIC_API_KEY "$WORKER_FILE")"
    if [ -n "$key" ] && ! [[ "$key" =~ ^[A-Za-z0-9_-]{20,}$ ]]; then
        problems+=("ANTHROPIC_API_KEY trong worker.env sai dinh dang (dan nguyen khoa, khong dau nhay)")
    fi
fi
if [ "$claude" = "true" ] && [ -z "$key" ]; then
    problems+=("APP_CLAUDE_ENABLED=true nhung worker.env chua co ANTHROPIC_API_KEY (README, muc Hoi Claude)")
fi

# De xuat chu dong (SRS P2). Cung luat voi SuggestionSettings.java: gia tri la thi app khong khoi dong, nen bao truoc o
# day. Quet chung gio voi tin buoi sang (P3): tat tin ma bat de xuat thi khong bao gio co de xuat nao.
check_single APP_SUGGESTIONS || true
check_single APP_DAILY_BRIEF_AT || true
suggestions="$(value_of APP_SUGGESTIONS)"
case "$suggestions" in
    "" | off | silent) ;;
    *) problems+=("APP_SUGGESTIONS chi nhan off hoac silent (ban nay chua co dot nhan)") ;;
esac
if [ "$suggestions" = "silent" ] && grep -qE '^APP_DAILY_BRIEF_AT=[[:space:]]*$' "$FILE"; then
    problems+=("APP_SUGGESTIONS=silent nhung APP_DAILY_BRIEF_AT de trong: tin buoi sang tat thi cung khong quet (SRS P3)")
fi

if [ "${#problems[@]}" -gt 0 ]; then
    echo "LOI: app.env hoac worker.env chua dung:" >&2
    for p in "${problems[@]}"; do
        echo "  - $p" >&2
    done
    exit 1
fi
echo "app.env: du bien bat buoc, gui nhac qua Telegram. Nut Hoi Claude: $([ "$claude" = "true" ] && echo dang bat || echo dang tat)." \
     "Nhom Telegram: $([ -n "$group" ] && echo co || echo khong). De xuat chu dong:" \
     "$([ "$suggestions" = "silent" ] && echo "dot im lang" || echo "dang tat")."
