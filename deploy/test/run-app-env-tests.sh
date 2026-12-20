#!/usr/bin/env bash
# Test deploy/check-app-env.sh. Chay o thu muc goc:
#     docker run --rm -v "${PWD}:/w" -w /w ubuntu:24.04 bash deploy/test/run-app-env-tests.sh
# Gia tri trong test la gia, khong phai bi mat that.
set -uo pipefail

CHECK="$(cd "$(dirname "$0")/.." && pwd)/check-app-env.sh"
WORK="$(mktemp -d)"
trap 'rm -rf "$WORK"' EXIT
pass=0
fail=0

valid() {
    cat <<'V'
POSTGRES_DB=pis_db
POSTGRES_USER=pis_user
POSTGRES_PASSWORD=matkhaugia
APP_ADMIN_USERNAME=chu
APP_ADMIN_PASSWORD=matkhaugia2
APP_JWT_SECRET=khoagia+/=
APP_NOTIFY_SENDER=telegram
APP_TELEGRAM_BOT_TOKEN=123456:ABC_def-GHI
APP_TELEGRAM_CHAT_ID=987654321
V
}

# expect <ten ca> <ma thoat mong doi> <chuoi phai co trong stderr, rong = khong kiem> <noi dung file>
expect() {
    local name="$1" want="$2" needle="$3" content="$4"
    printf '%s' "$content" > "$WORK/app.env"
    out="$(bash "$CHECK" "$WORK/app.env" 2>&1)"
    code=$?
    if [ "$code" -ne "$want" ]; then
        echo "DO   $name: ma thoat $code, mong $want"; echo "$out"; fail=$((fail + 1)); return
    fi
    if [ -n "$needle" ] && ! grep -qF -- "$needle" <<<"$out"; then
        echo "DO   $name: thieu \"$needle\""; echo "$out"; fail=$((fail + 1)); return
    fi
    # Khong bao gio in gia tri bi mat.
    for secret in matkhaugia matkhaugia2 khoagia 123456:ABC_def-GHI 987654321; do
        if grep -qF -- "$secret" <<<"$out"; then
            echo "DO   $name: lo gia tri bi mat"; fail=$((fail + 1)); return
        fi
    done
    echo "XANH $name"; pass=$((pass + 1))
}

expect "file hop le" 0 "" "$(valid)"$'\n'
expect "thieu token" 1 "thieu APP_TELEGRAM_BOT_TOKEN" "$(valid | grep -v '^APP_TELEGRAM_BOT_TOKEN=')"$'\n'
expect "thieu sender" 1 "thieu APP_NOTIFY_SENDER" "$(valid | grep -v '^APP_NOTIFY_SENDER=')"$'\n'
expect "sender de trong" 1 "thieu APP_NOTIFY_SENDER" "$(valid | sed 's/^APP_NOTIFY_SENDER=.*/APP_NOTIFY_SENDER=/')"$'\n'
expect "ban that khong dung log" 1 "phai la telegram" "$(valid | sed 's/^APP_NOTIFY_SENDER=.*/APP_NOTIFY_SENDER=log/')"$'\n'
expect "thieu chat id" 1 "thieu APP_TELEGRAM_CHAT_ID" "$(valid | grep -v '^APP_TELEGRAM_CHAT_ID=')"$'\n'
expect "token sai dinh dang" 1 "APP_TELEGRAM_BOT_TOKEN sai dinh dang" "$(valid | sed 's/^APP_TELEGRAM_BOT_TOKEN=.*/APP_TELEGRAM_BOT_TOKEN="123456:ABC_def-GHI"/')"$'\n'
expect "chat id khong phai so" 1 "APP_TELEGRAM_CHAT_ID phai la so" "$(valid | sed 's/^APP_TELEGRAM_CHAT_ID=.*/APP_TELEGRAM_CHAT_ID=abc987654321/')"$'\n'
expect "chat id nhom (so am)" 0 "" "$(valid | sed 's/^APP_TELEGRAM_CHAT_ID=.*/APP_TELEGRAM_CHAT_ID=-100987654321/')"$'\n'
expect "bien trung" 1 "APP_NOTIFY_SENDER xuat hien 2 lan" "$(valid)"$'\n'"APP_NOTIFY_SENDER=log"$'\n'
expect "CRLF" 1 "CRLF" "$(valid | sed 's/$/\r/')"$'\n'
expect "thieu bien cu (JWT)" 1 "thieu APP_JWT_SECRET" "$(valid | grep -v '^APP_JWT_SECRET=')"$'\n'
expect "chu thich va dong trong" 0 "" "# ghi chu"$'\n\n'"$(valid)"$'\n'
expect "xoa toan bo dang bat" 1 "APP_DATA_WIPE_ENABLED dang bat" "$(valid)"$'\n'"APP_DATA_WIPE_ENABLED=true"$'\n'"APP_INSTANCE_NAME=server"$'\n'
expect "xoa toan bo bat kieu yes" 1 "APP_DATA_WIPE_ENABLED dang bat" "$(valid)"$'\n'"APP_DATA_WIPE_ENABLED=yes"$'\n'
expect "xoa toan bo dat false" 0 "" "$(valid)"$'\n'"APP_DATA_WIPE_ENABLED=false"$'\n'
expect "xoa toan bo de trong" 0 "" "$(valid)"$'\n'"APP_DATA_WIPE_ENABLED="$'\n'
expect "xoa toan bo lap dong" 1 "APP_DATA_WIPE_ENABLED xuat hien 2 lan" "$(valid)"$'\n'"APP_DATA_WIPE_ENABLED=false"$'\n'"APP_DATA_WIPE_ENABLED=true"$'\n'
expect "ten moi truong lap dong" 1 "APP_INSTANCE_NAME xuat hien 2 lan" "$(valid)"$'\n'"APP_INSTANCE_NAME=server"$'\n'"APP_INSTANCE_NAME=dev"$'\n'

echo
echo "Xanh: $pass, do: $fail"
[ "$fail" -eq 0 ]
