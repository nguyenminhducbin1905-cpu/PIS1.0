#!/usr/bin/env bash
# Dieu kien cua check viet trong nhay don va chay bang eval: bien (vd rc) duoc doc o do nen shellcheck
# khong thay (SC2034) va tuong nham la quen mo nhay (SC2016).
# shellcheck disable=SC2034,SC2016
# Dac ta chay duoc cua pis-backup.sh: docker, rclone, age, curl, date la lenh gia lap (test/stubs), moi ca mot thu muc rieng.
# Chay tren Linux (may ao) hoac tu thu muc goc du an tren Windows bang Docker:
#   docker run --rm -v "${PWD}:/w" -w /w ubuntu:24.04 bash deploy/backup/test/run-tests.sh
set -u
HERE="$(cd "$(dirname "$0")" && pwd)"
SCRIPT="$HERE/../pis-backup.sh"
STUBS="$(mktemp -d)"
cp "$HERE"/stubs/* "$STUBS"/ && chmod +x "$STUBS"/*
pass=0; fail=0
setup() {
  T="$(mktemp -d)"; mkdir -p "$T/etc" "$T/pis" "$T/ct" "$T/remote" "$T/local"
  printf 'PIS_DIR=%s\nB2_TARGET=b2pis:bucket\nHC_BACKUP_URL=https://hc-ping.com/backup-uuid\n' "$T/pis" > "$T/etc/backup.env"
  chmod 600 "$T/etc/backup.env"
  echo "age1pq1testkey" > "$T/etc/age-recipient.txt"; touch "$T/etc/rclone.conf"
  export PIS_BACKUP_CONFIG="$T/etc/backup.env" PIS_AGE_RECIPIENT="$T/etc/age-recipient.txt" \
         PIS_RCLONE_CONFIG="$T/etc/rclone.conf" PIS_BACKUP_DIR="$T/local" PIS_BACKUP_LOCK="$T/lock" \
         PIS_DB_WAIT_SECONDS=5 FAKE_CT="$T/ct" FAKE_REMOTE="$T/remote" CURL_LOG="$T/curl.log" PATH="$STUBS:$PATH"
  : > "$T/curl.log"
}
run() { bash "${1:-$SCRIPT}" > "$T/out.log" 2>&1; echo $?; }
check() { if eval "$2"; then pass=$((pass+1)); echo "  dat:  $1"; else fail=$((fail+1)); echo "  HONG: $1"; echo "----- out"; cat "$T/out.log"; echo "----- curl"; cat "$T/curl.log"; fi; }
unset_fail() { unset FAIL_READY FAIL_DUMP FAIL_LIST FAIL_AGE FAIL_UPLOAD CORRUPT_UPLOAD FAIL_LIST_REMOTE DUMP_PAD FAKE_DATE; }

echo "1. Duong thanh cong"
setup; unset_fail; export FAKE_DATE="2026-12-19 03:15:00"
rc=$(run)
check "thoat 0" '[ "$rc" = 0 ]'
check "co /start roi ping thanh cong, khong co /fail" 'grep -q "backup-uuid/start" "$T/curl.log" && grep -q "backup-uuid | OK pis-20261219-031500" "$T/curl.log" && ! grep -q /fail "$T/curl.log"'
check "/start dung truoc ping thanh cong" '[ "$(head -1 "$T/curl.log" | cut -d" " -f1)" = "https://hc-ping.com/backup-uuid/start" ]'
check "daily co 1 file" '[ "$(ls "$T/remote/bucket/daily" | wc -l)" = 1 ]'
check "monthly co 1 file (lan dau trong thang)" '[ "$(ls "$T/remote/bucket/monthly" | wc -l)" = 1 ]'
check "file tren B2 la dinh dang age" '[ "$(head -1 "$T/remote/bucket/daily/pis-20261219-031500.dump.age")" = "age-encryption.org/v1" ]'
check "ban tai cho: 1 file, quyen 600, dir 700" '[ "$(ls "$T/local" | wc -l)" = 1 ] && [ "$(stat -c %a "$T/local/pis-20261219-031500.dump")" = 600 ] && [ "$(stat -c %a "$T/local")" = 700 ]'
check "file tam trong container da xoa" '[ ! -e "$T/ct/tmp/pis-backup.dump" ]'

echo "2. Lan thu hai cung thang: monthly khong day lai"
export FAKE_DATE="2026-12-20 03:15:00"; : > "$T/curl.log"; rc=$(run)
check "thoat 0" '[ "$rc" = 0 ]'
check "daily 2, monthly van 1" '[ "$(ls "$T/remote/bucket/daily" | wc -l)" = 2 ] && [ "$(ls "$T/remote/bucket/monthly" | wc -l)" = 1 ]'
check "bao 'da co tu truoc'" 'grep -q "ban thang: da co tu truoc" "$T/curl.log"'

echo "3. Sang thang moi: monthly them 1"
export FAKE_DATE="2027-01-01 03:15:00"; rc=$(run)
check "monthly 2" '[ "$(ls "$T/remote/bucket/monthly" | wc -l)" = 2 ]'

echo "4. Giu dung 7 ban tai cho (theo so file)"
for d in 02 03 04 05 06 07 08 09; do export FAKE_DATE="2027-01-$d 03:15:00"; run > /dev/null; done
check "tai cho con 7" '[ "$(ls "$T/local" | wc -l)" = 7 ]'
check "giu ban moi nhat, xoa ban cu nhat" '[ -e "$T/local/pis-20270109-031500.dump" ] && [ ! -e "$T/local/pis-20261219-031500.dump" ]'
check "B2 khong bi xoa gi (daily 11)" '[ "$(ls "$T/remote/bucket/daily" | wc -l)" = 11 ]'

echo "5. pg_dump loi"
setup; unset_fail; export FAIL_DUMP=1; rc=$(run)
check "thoat khac 0" '[ "$rc" != 0 ]'
check "/fail neu buoc dump" 'grep -q "/fail | Backup PIS loi o buoc: dump" "$T/curl.log"'
check "khong co ping thanh cong" '! grep -q "backup-uuid | OK" "$T/curl.log"'
check "khong day gi len B2" '[ ! -d "$T/remote/bucket" ]'

echo "6. Dump qua nho"
setup; unset_fail; export DUMP_PAD=100; rc=$(run)
check "/fail o buoc kiem tra dump" '[ "$rc" != 0 ] && grep -q "buoc: kiem tra dump" "$T/curl.log"'
check "khong luu ban tai cho" '[ "$(ls "$T/local" | wc -l)" = 0 ]'

echo "7. pg_restore --list loi (dump hong)"
setup; unset_fail; export FAIL_LIST=1; rc=$(run)
check "/fail o buoc kiem tra dump, file tam container da don" '[ "$rc" != 0 ] && grep -q "buoc: kiem tra dump" "$T/curl.log" && [ ! -e "$T/ct/tmp/pis-backup.dump" ]'

echo "8. Upload loi: giu ban tai cho, khong don, bao /fail"
setup; unset_fail; export FAKE_DATE="2026-12-19 03:15:00"
mkdir -p "$T/local"; for i in 1 2 3 4 5 6 7 8; do touch "$T/local/pis-2026120${i}-000000.dump"; done
export FAIL_UPLOAD=1; rc=$(run)
check "/fail o buoc day len B2 (daily)" '[ "$rc" != 0 ] && grep -q "buoc: day len B2 (daily)" "$T/curl.log"'
check "khong don ban tai cho khi upload loi (9 file)" '[ "$(ls "$T/local" | wc -l)" = 9 ]'

echo "9. File tren B2 khong khop kich thuoc"
setup; unset_fail; export CORRUPT_UPLOAD=1; rc=$(run)
check "/fail vi kiem tra B2 khong khop" '[ "$rc" != 0 ] && grep -q "buoc: day len B2 (daily)" "$T/curl.log" && grep -q "khong khop" "$T/out.log"'

echo "10. Liet ke B2 loi that (khong phai thu muc chua co)"
setup; unset_fail; export FAIL_LIST_REMOTE=1; rc=$(run)
check "/fail, khong coi nhu thu muc rong" '[ "$rc" != 0 ] && grep -q "/fail" "$T/curl.log" && grep -q "Khong liet ke duoc" "$T/out.log"'

echo "11. CSDL khong san sang"
setup; unset_fail; export FAIL_READY=1; rc=$(run)
check "/fail o buoc cho CSDL" '[ "$rc" != 0 ] && grep -q "buoc: cho CSDL san sang" "$T/curl.log"'

echo "12. Thieu file cau hinh: dung, khong ping"
setup; unset_fail; rm "$T/etc/backup.env"; rc=$(run)
check "thoat khac 0, khong goi curl" '[ "$rc" != 0 ] && [ ! -s "$T/curl.log" ]'

echo "13. Cau hinh quyen 644: tu choi"
setup; unset_fail; chmod 644 "$T/etc/backup.env"; rc=$(run)
check "tu choi chay" '[ "$rc" != 0 ] && grep -q "quyen 600" "$T/out.log"'

echo "14. Khoa cong khai sai: /fail o buoc kiem tra cau hinh"
setup; unset_fail; echo "xyz" > "$T/etc/age-recipient.txt"; rc=$(run)
check "/fail kiem tra cau hinh" '[ "$rc" != 0 ] && grep -q "buoc: kiem tra cau hinh" "$T/curl.log"'

echo "15. Dang co mot lan khac chay (khoa): bo qua, thoat 0"
setup; unset_fail; exec 8> "$T/lock"; flock -n 8; rc=$(run); exec 8>&-
check "thoat 0, khong ping" '[ "$rc" = 0 ] && [ ! -s "$T/curl.log" ] && grep -q "dang chay" "$T/out.log"'

echo "16. age loi"
setup; unset_fail; export FAIL_AGE=1; rc=$(run)
check "/fail o buoc ma hoa, ban tai cho van luu" '[ "$rc" != 0 ] && grep -q "buoc: ma hoa" "$T/curl.log" && [ "$(ls "$T/local" | wc -l)" = 1 ]'

echo "17. Khoa may ao khong co readFiles: copyto phai kem --no-check-dest"
setup; unset_fail; sed 's/ --no-check-dest / /' "$SCRIPT" > "$T/thieu-co.sh"
check "pis-backup.sh co --no-check-dest, ban bo co thi khong" 'grep -q "copyto --no-check-dest " "$SCRIPT" && ! grep -q -- "--no-check-dest " "$T/thieu-co.sh"'
rc=$(run "$T/thieu-co.sh")
check "bo co thi hong o buoc day len B2 nhu B2 that (HEAD 401)" '[ "$rc" != 0 ] && grep -q "buoc: day len B2 (daily)" "$T/curl.log" && grep -q "HEAD for download" "$T/out.log"'

echo; echo "KET QUA: $pass dat, $fail hong"
[ "$fail" = 0 ]
