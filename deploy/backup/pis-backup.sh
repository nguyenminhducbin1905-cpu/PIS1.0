#!/usr/bin/env bash
# PIS: sao luu CSDL hang ngay. Cai vao /usr/local/sbin/pis-backup boi deploy/remote-release.sh,
# chay boi pis-backup.timer bang root (khong can sudo, nen khong dinh bay pty cua sudo-rs).
# Thu tu: cho CSDL -> dump trong container -> kiem tra (pg_restore --list, chu ky PGDMP, kich thuoc)
#   -> luu ban tai cho -> ma hoa age (khoa cong khai: may ao KHONG giai ma duoc)
#   -> day len B2 daily/ (va monthly/ neu thang nay chua co) -> so kich thuoc tren B2
#   -> don ban tai cho (giu KEEP_LOCAL ban moi nhat, chi sau khi upload dat) -> bao healthchecks.
# Healthchecks: /start luc bat dau, ping thuong chi khi MOI buoc dat, /fail kem ten buoc khi loi.
# Ban cu tren B2 do lifecycle rule cua bucket don (deploy/backup/b2-lifecycle.json); khoa cua may ao khong co quyen xoa.
set -euo pipefail

# Duong dan doi duoc qua bien moi truong CHI de chay thu; ban that dung mac dinh.
CONFIG="${PIS_BACKUP_CONFIG:-/etc/pis/backup.env}"
RECIPIENT_FILE="${PIS_AGE_RECIPIENT:-/etc/pis/age-recipient.txt}"
RCLONE_CONFIG_FILE="${PIS_RCLONE_CONFIG:-/etc/pis/rclone.conf}"
LOCAL_DIR="${PIS_BACKUP_DIR:-/var/backups/pis}"
LOCK_FILE="${PIS_BACKUP_LOCK:-/run/pis-backup.lock}"
KEEP_LOCAL=7
MIN_DUMP_BYTES=4096
DB_WAIT_SECONDS="${PIS_DB_WAIT_SECONDS:-180}"
CONTAINER_DUMP=/tmp/pis-backup.dump

STEP="khoi dong"
WORK=""
DUMP_STARTED=0

log() { echo "[pis-backup] $*"; }
die() { log "LOI: $*" >&2; exit 1; }

hc_ping() {  # hc_ping <hau to: "" | /start | /fail> [noi dung]
    curl -fsS -m 10 --retry 3 -o /dev/null --data-raw "${2:-}" "${HC_BACKUP_URL}${1}" \
        || log "Canh bao: khong bao duoc healthchecks (${1:-ok})"
}

on_exit() {
    local code=$?
    if [ -n "$WORK" ]; then
        rm -rf "$WORK"
    fi
    if [ "$DUMP_STARTED" = 1 ]; then
        docker compose exec -T db rm -f "$CONTAINER_DUMP" < /dev/null > /dev/null 2>&1 || true
    fi
    if [ "$code" -ne 0 ]; then
        hc_ping /fail "Backup PIS loi o buoc: $STEP (ma $code). Xem: sudo journalctl -u pis-backup -n 50"
    fi
}

[ -f "$CONFIG" ] || die "Chua co $CONFIG (xem README, muc Backup)."
[ "$(stat -c '%a %U' "$CONFIG")" = "600 root" ] || die "$CONFIG phai thuoc root va co quyen 600."
# shellcheck source=/dev/null
. "$CONFIG"
[ -n "${HC_BACKUP_URL:-}" ] || die "Thieu HC_BACKUP_URL trong $CONFIG."
PIS_DIR="${PIS_DIR:-/home/pisx1/pis}"

exec 9> "$LOCK_FILE"
if ! flock -n 9; then
    log "Mot lan backup khac dang chay, bo qua."
    exit 0
fi

trap on_exit EXIT

STEP="kiem tra cau hinh"
[ -n "${B2_TARGET:-}" ] || die "Thieu B2_TARGET trong $CONFIG."
for cmd in docker age rclone curl; do
    command -v "$cmd" > /dev/null || die "Thieu lenh $cmd."
done
[ -f "$RCLONE_CONFIG_FILE" ] || die "Chua co $RCLONE_CONFIG_FILE."
grep -q '^age1' "$RECIPIENT_FILE" 2> /dev/null || die "$RECIPIENT_FILE khong co khoa cong khai age."
cd "$PIS_DIR"
rclone() { command rclone --config "$RCLONE_CONFIG_FILE" "$@"; }

hc_ping /start

STEP="cho CSDL san sang"
waited=0
until docker compose exec -T db sh -c 'pg_isready -q -U "$POSTGRES_USER" -d "$POSTGRES_DB"' < /dev/null > /dev/null 2>&1; do
    [ "$waited" -lt "$DB_WAIT_SECONDS" ] || die "CSDL khong san sang sau ${DB_WAIT_SECONDS}s."
    sleep 5
    waited=$((waited + 5))
done

NAME="pis-$(date +%Y%m%d-%H%M%S)"
WORK="$(mktemp -d)"

STEP="dump"
DUMP_STARTED=1
# shellcheck disable=SC2016
docker compose exec -T db sh -c 'pg_dump -U "$POSTGRES_USER" -d "$POSTGRES_DB" -Fc -f "$1"' _ "$CONTAINER_DUMP" < /dev/null

STEP="kiem tra dump"
docker compose exec -T db pg_restore --list "$CONTAINER_DUMP" < /dev/null > /dev/null
docker compose cp "db:$CONTAINER_DUMP" "$WORK/$NAME.dump" > /dev/null
docker compose exec -T db rm -f "$CONTAINER_DUMP" < /dev/null
DUMP_STARTED=0
size="$(stat -c %s "$WORK/$NAME.dump")"
[ "$size" -ge "$MIN_DUMP_BYTES" ] || die "Ban dump qua nho ($size byte)."
[ "$(head -c 5 "$WORK/$NAME.dump")" = "PGDMP" ] || die "Ban dump khong dung dinh dang pg_dump."

STEP="luu ban tai cho"
install -d -m 700 "$LOCAL_DIR"
install -m 600 "$WORK/$NAME.dump" "$LOCAL_DIR/$NAME.dump"

STEP="ma hoa"
age -R "$RECIPIENT_FILE" -o "$WORK/$NAME.dump.age" "$WORK/$NAME.dump"
[ "$(head -n 1 "$WORK/$NAME.dump.age")" = "age-encryption.org/v1" ] || die "File ma hoa khong dung dinh dang age."
enc_size="$(stat -c %s "$WORK/$NAME.dump.age")"

list_dir() {  # list_dir <thu muc tren B2> [tuy chon lsf]: thu muc chua co thi tra rong, loi khac thi dung
    local out
    if out="$(rclone lsf "${@:2}" "$B2_TARGET/$1/" 2>&1)"; then
        printf '%s\n' "$out"
    elif grep -q 'directory not found' <<< "$out"; then
        return 0
    else
        die "Khong liet ke duoc $1/ tren B2: $out"
    fi
}

upload() {  # upload <daily|monthly>: day len roi so kich thuoc tren B2 voi ban tai cho
    # --no-check-dest: khoa cua may ao khong co readFiles. Thieu co nay, rclone HEAD file dich truoc khi day
    # va B2 tra 401. Ten file theo tung giay nen khong trung; viec xac nhan lam bang lsf ben duoi (chi can listFiles).
    rclone copyto --no-check-dest "$WORK/$NAME.dump.age" "$B2_TARGET/$1/$NAME.dump.age"
    local listing listed
    listing="$(list_dir "$1" --format sp)"
    listed="$(grep -F ";$NAME.dump.age" <<< "$listing" || true)"
    [ "$listed" = "$enc_size;$NAME.dump.age" ] || die "Kiem tra tren B2 khong khop ($1/): '${listed:-khong thay file}'."
}

STEP="day len B2 (daily)"
upload daily

STEP="ban thang tren B2"
month_note="da co tu truoc"
monthly_files="$(list_dir monthly)"
if ! grep -q "^pis-$(date +%Y%m)" <<< "$monthly_files"; then
    upload monthly
    month_note="vua day len"
fi

STEP="don ban tai cho"
mapfile -t locals < <(find "$LOCAL_DIR" -maxdepth 1 -name 'pis-*.dump' -printf '%f\n' | sort -r)
for old in "${locals[@]:KEEP_LOCAL}"; do
    rm -f -- "${LOCAL_DIR:?}/$old"
done
kept="$(find "$LOCAL_DIR" -maxdepth 1 -name 'pis-*.dump' | wc -l)"

STEP="bao thanh cong"
summary="OK $NAME.dump.age ($enc_size byte); ban thang: $month_note; tai cho: $kept ban"
hc_ping "" "$summary"
log "$summary"
