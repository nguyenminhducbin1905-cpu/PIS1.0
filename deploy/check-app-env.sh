#!/usr/bin/env bash
# Kiem tra ~/pis/app.env cua ban that TRUOC khi phat hanh (remote-release.sh goi; test: deploy/test/run-app-env-tests.sh).
#     bash check-app-env.sh <duong dan app.env>
# Thoat 0 neu du dieu kien; thoat 1 va liet ke TEN bien loi. KHONG BAO GIO in gia tri (file chua bi mat).
# Luat (SRS R12, muc Kenh gui): ban that bat buoc gui qua Telegram. Che do "log" chi danh cho dev va test:
# o ban that no ghi nhac la "Da gui" ma khong ai nhan, dung loi im lang ma R12 cam.
set -euo pipefail

FILE="${1:?Thieu duong dan app.env}"
REQUIRED=(POSTGRES_DB POSTGRES_USER POSTGRES_PASSWORD APP_ADMIN_USERNAME APP_ADMIN_PASSWORD APP_JWT_SECRET
          APP_NOTIFY_SENDER APP_TELEGRAM_BOT_TOKEN APP_TELEGRAM_CHAT_ID)
problems=()

[ -r "$FILE" ] || { echo "LOI: khong doc duoc $FILE" >&2; exit 1; }

if grep -q $'\r' "$FILE"; then
    problems+=("app.env co ky tu xuong dong kieu Windows (CRLF), gia tri se dinh ky tu \\r. Sua: sed -i 's/\\r\$//' app.env")
fi

# Gia tri cua mot bien (dong dau tien "TEN=..."); rong neu khong co. Chi dung de kiem, khong in ra.
value_of() {
    sed -n "s/^$1=//p" "$FILE" | head -n 1
}

for key in "${REQUIRED[@]}"; do
    count="$(grep -c "^$key=" "$FILE" || true)"
    if [ "$count" -gt 1 ]; then
        # Docker lay dong SAU CUNG, khong bao loi: hai dong khac nhau la loi im lang.
        problems+=("$key xuat hien $count lan (chi giu mot dong)")
    elif [ -z "$(value_of "$key")" ]; then
        problems+=("thieu $key hoac de trong")
    fi
done

sender="$(value_of APP_NOTIFY_SENDER)"
if [ -n "$sender" ] && [ "$sender" != "telegram" ]; then
    problems+=("APP_NOTIFY_SENDER phai la telegram o ban that (\"log\" chi cho dev va test)")
fi
token="$(value_of APP_TELEGRAM_BOT_TOKEN)"
if [ -n "$token" ] && ! [[ "$token" =~ ^[0-9]+:[A-Za-z0-9_-]+$ ]]; then
    problems+=("APP_TELEGRAM_BOT_TOKEN sai dinh dang (dang dung: so:chuoi, khong dau nhay, khong khoang trang)")
fi
chat_id="$(value_of APP_TELEGRAM_CHAT_ID)"
if [ -n "$chat_id" ] && ! [[ "$chat_id" =~ ^-?[0-9]+$ ]]; then
    problems+=("APP_TELEGRAM_CHAT_ID phai la so (khong dau nhay, khong khoang trang)")
fi

if [ "${#problems[@]}" -gt 0 ]; then
    echo "LOI: app.env chua dung:" >&2
    for p in "${problems[@]}"; do
        echo "  - $p" >&2
    done
    exit 1
fi
echo "app.env: du bien bat buoc, gui nhac qua Telegram."
