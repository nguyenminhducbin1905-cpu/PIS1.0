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

# expect <ten ca> <ma thoat mong doi> <chuoi phai co trong stderr, rong = khong kiem> <app.env> [worker.env]
# Khong co tham so thu nam thi worker.env khong ton tai.
expect() {
    local name="$1" want="$2" needle="$3" content="$4"
    printf '%s' "$content" > "$WORK/app.env"
    rm -f "$WORK/worker.env"
    [ "$#" -lt 5 ] || printf '%s' "$5" > "$WORK/worker.env"
    out="$(bash "$CHECK" "$WORK/app.env" "$WORK/worker.env" 2>&1)"
    code=$?
    if [ "$code" -ne "$want" ]; then
        echo "DO   $name: ma thoat $code, mong $want"; echo "$out"; fail=$((fail + 1)); return
    fi
    if [ -n "$needle" ] && ! grep -qF -- "$needle" <<<"$out"; then
        echo "DO   $name: thieu \"$needle\""; echo "$out"; fail=$((fail + 1)); return
    fi
    # Khong bao gio in gia tri bi mat.
    for secret in matkhaugia matkhaugia2 khoagia 123456:ABC_def-GHI 987654321 khoa-claude-gia 777888 100555666777; do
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

# Nhom co bot Claude (SRS TG8).
GROUP="APP_TELEGRAM_GROUP_ID=-100555666777"
BOT="APP_TELEGRAM_CLAUDE_BOT_TOKEN=777888:JKL_mno-PQR"
expect "khong co nhom" 0 "Nhom Telegram: khong" "$(valid)"$'\n'"APP_TELEGRAM_GROUP_ID="$'\n'
expect "nhom du hai bien" 0 "Nhom Telegram: co" "$(valid)"$'\n'"$GROUP"$'\n'"$BOT"$'\n'
expect "nhom thieu token bot Claude" 1 "phai co cung nhau" "$(valid)"$'\n'"$GROUP"$'\n'
expect "nhom thieu so cua nhom" 1 "phai co cung nhau" "$(valid)"$'\n'"$BOT"$'\n'
expect "so cua nhom thieu dau tru" 1 "bat dau bang dau tru" "$(valid)"$'\n'"APP_TELEGRAM_GROUP_ID=100555666777"$'\n'"$BOT"$'\n'
expect "token bot Claude sai dinh dang" 1 "APP_TELEGRAM_CLAUDE_BOT_TOKEN sai dinh dang" "$(valid)"$'\n'"$GROUP"$'\n''APP_TELEGRAM_CLAUDE_BOT_TOKEN="777888:JKL"'$'\n'
expect "bot Claude trung bot PIS" 1 "phai la mot bot khac" "$(valid)"$'\n'"$GROUP"$'\n'"APP_TELEGRAM_CLAUDE_BOT_TOKEN=123456:ABC_def-GHI"$'\n'
expect "co nhom ma chat id la so nhom" 1 "phai la so tai khoan cua chu" "$(valid | sed 's/^APP_TELEGRAM_CHAT_ID=.*/APP_TELEGRAM_CHAT_ID=-100555666777/')"$'\n'"$GROUP"$'\n'"$BOT"$'\n'
expect "so cua nhom lap dong" 1 "APP_TELEGRAM_GROUP_ID xuat hien 2 lan" "$(valid)"$'\n'"$GROUP"$'\n'"$GROUP"$'\n'"$BOT"$'\n'
expect "token bot Claude lap dong" 1 "APP_TELEGRAM_CLAUDE_BOT_TOKEN xuat hien 2 lan" "$(valid)"$'\n'"$GROUP"$'\n'"$BOT"$'\n'"$BOT"$'\n'

# Nut Hoi Claude (SRS H9).
KEY="ANTHROPIC_API_KEY=khoa-claude-gia_0123456789"
ON="$(valid)"$'\n'"APP_CLAUDE_ENABLED=true"$'\n'
expect "Claude tat, khong co worker.env" 0 "Hoi Claude: dang tat" "$(valid)"$'\n'
expect "Claude tat, worker.env da co khoa" 0 "Hoi Claude: dang tat" "$(valid)"$'\n'"APP_CLAUDE_ENABLED=false"$'\n' "$KEY"$'\n'
expect "Claude bat, co khoa" 0 "Hoi Claude: dang bat" "$ON" "# khoa"$'\n\n'"$KEY"$'\n'
expect "Claude bat, khoa khong co xuong dong cuoi" 0 "Hoi Claude: dang bat" "$ON" "$KEY"
expect "Claude bat, khong co worker.env" 1 "chua co ANTHROPIC_API_KEY" "$ON"
expect "Claude bat, khoa de trong" 1 "chua co ANTHROPIC_API_KEY" "$ON" "ANTHROPIC_API_KEY="$'\n'
expect "Claude bat kieu yes" 1 "chi nhan true hoac false" "$(valid)"$'\n'"APP_CLAUDE_ENABLED=yes"$'\n' "$KEY"$'\n'
expect "APP_CLAUDE_ENABLED lap dong" 1 "APP_CLAUDE_ENABLED xuat hien 2 lan" "$ON""APP_CLAUDE_ENABLED=false"$'\n' "$KEY"$'\n'
expect "khoa Claude nam trong app.env" 1 "khong duoc nam trong app.env" "$(valid)"$'\n'"$KEY"$'\n'
expect "worker.env co bien khac" 1 "chi duoc co dung mot dong" "$ON" "$KEY"$'\n'"POSTGRES_PASSWORD=matkhaugia"$'\n'
expect "worker.env dan nham lenh vao cho khoa" 1 "chi duoc co dung mot dong" "$ON" "ANTHROPIC_API_KEY=git push origin main"$'\n'
expect "worker.env kieu Windows" 1 "chi duoc co dung mot dong" "$ON" "$KEY"$'\r\n'
expect "khoa co dau nhay" 1 "sai dinh dang" "$ON" 'ANTHROPIC_API_KEY="khoa-claude-gia_0123456789"'$'\n'
expect "khoa lap dong" 1 "xuat hien nhieu lan" "$ON" "$KEY"$'\n'"$KEY"$'\n'

# De xuat chu dong (SRS P2, P3).
expect "khong co bien de xuat" 0 "De xuat chu dong: dang tat" "$(valid)"$'\n'
expect "de xuat de trong" 0 "De xuat chu dong: dang tat" "$(valid)"$'\n'"APP_SUGGESTIONS="$'\n'
expect "de xuat off" 0 "De xuat chu dong: dang tat" "$(valid)"$'\n'"APP_SUGGESTIONS=off"$'\n'
expect "de xuat im lang" 0 "De xuat chu dong: dot im lang" "$(valid)"$'\n'"APP_SUGGESTIONS=silent"$'\n'
expect "de xuat im lang, co gio tin buoi sang" 0 "dot im lang" "$(valid)"$'\n'"APP_SUGGESTIONS=silent"$'\n'"APP_DAILY_BRIEF_AT=06:30"$'\n'
expect "de xuat on chua co trong ban nay" 1 "chi nhan off hoac silent" "$(valid)"$'\n'"APP_SUGGESTIONS=on"$'\n'
expect "de xuat go sai" 1 "chi nhan off hoac silent" "$(valid)"$'\n'"APP_SUGGESTIONS=Silent"$'\n'
expect "de xuat lap dong" 1 "APP_SUGGESTIONS xuat hien 2 lan" "$(valid)"$'\n'"APP_SUGGESTIONS=off"$'\n'"APP_SUGGESTIONS=silent"$'\n'
expect "de xuat bat ma tin buoi sang tat" 1 "tin buoi sang tat thi cung khong quet" "$(valid)"$'\n'"APP_SUGGESTIONS=silent"$'\n'"APP_DAILY_BRIEF_AT="$'\n'
expect "de xuat tat, tin buoi sang tat" 0 "dang tat" "$(valid)"$'\n'"APP_DAILY_BRIEF_AT="$'\n'

echo
echo "Xanh: $pass, do: $fail"
[ "$fail" -eq 0 ]
