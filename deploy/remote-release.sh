#!/usr/bin/env bash
# Chay tren may chu (may ao). deploy/release.ps1 chep file nay len ~/pis/incoming/ va goi:
#     bash pis/incoming/remote-release.sh <phien ban>
# Moi lan phat hanh file nay bi ghi de: khong sua tay tren may chu.
# Thu tu: kiem tra (ca app.env va dong ho, xem check-app-env.sh) -> dump CSDL (bang cau hinh CU) roi doc lai
#   -> nap hai image -> cai cau hinh moi -> khoi dong app, cho healthy -> khoi dong worker (hong thi chi canh bao)
#   -> cai backup + heartbeat (deploy/backup/) va chay thu mot lan backup -> don dep.
# Quay lui KHONG tu dong: neu migration da chay, chi doi image la chua du; script in ra cac lenh quay lui de lam tay.
set -euo pipefail

VERSION="${1:?Thieu phien ban, vi du: 0.1.0}"
PIS_DIR="$HOME/pis"
IN="$PIS_DIR/incoming"
IMAGES=(pis pis-worker)
KEEP_IMAGES=3
KEEP_DUMPS=10
HEALTH_TIMEOUT=180
WORKER_TIMEOUT=60
BACKUP_UNITS=(pis-backup.service pis-backup.timer pis-heartbeat.service pis-heartbeat.timer pis-heartbeat-pause.service)
WARNINGS=()

DUMP=""
OLD_VERSION=""
OLD_COMPOSE=""
STATUS=""

die() { echo "LOI: $*" >&2; exit 1; }
step() { echo; echo "== $*"; }
warn() { echo "CANH BAO: $*"; WARNINGS+=("$*"); }  # in ngay, va in lai o cuoi de khong bi troi mat

# Cho mot service healthy, toi da <so giay>. Qua han thi tra 1; trang thai cuoi nam o STATUS.
wait_healthy() {  # wait_healthy <service> <so giay>
    local id waited
    id="$(sudo docker compose ps -q "$1")"
    for ((waited = 0; waited < $2; waited += 5)); do
        STATUS="$(sudo docker inspect -f '{{.State.Health.Status}}' "$id" 2>/dev/null || true)"
        if [ "$STATUS" = "healthy" ]; then
            return 0
        fi
        sleep 5
    done
    return 1
}

# Cai file van ban cho root: bo \r (file soan tren Windows co the la CRLF), dat quyen, thay nguyen tu.
# Moi viec chay ben trong "sudo sh -c" nen du lieu khong di qua terminal gia cua sudo-rs.
install_root_file() {  # install_root_file <nguon> <dich> <quyen>
    # shellcheck disable=SC2016
    sudo sh -c 'tr -d "\r" < "$1" > "$2.tmp" && chown root:root "$2.tmp" && chmod "$3" "$2.tmp" && mv "$2.tmp" "$2"' _ "$1" "$2" "$3"
}

print_rollback() {
    if [ -z "$OLD_VERSION" ]; then
        echo "Khong co ban cu de quay lui (lan phat hanh dau)."
        return
    fi
    echo "Quay lui ve $OLD_VERSION (lam tay, dung thu tu):"
    echo "  cd $PIS_DIR"
    echo "  sudo docker compose stop app"
    if [ -n "$DUMP" ]; then
        # Khong dung "pg_restore --clean": dump cu khong biet bang cua ban moi, ma ai.embedding tro vao core.task nen Postgres
        # khong cho go core.task. Xoa ca hai schema roi nap lai, trong mot giao dich: dump hong thi CSDL van nguyen.
        echo "  sudo docker compose cp $DUMP db:/tmp/pis-restore.dump"
        echo "  sudo docker compose exec -T db sh -c 'pg_restore -f /tmp/pis-restore.sql /tmp/pis-restore.dump && psql -q -o /dev/null -1 -v ON_ERROR_STOP=1 -U \"\$POSTGRES_USER\" -d \"\$POSTGRES_DB\" -c \"DROP SCHEMA IF EXISTS core, ai CASCADE\" -f /tmp/pis-restore.sql' < /dev/null"
    fi
    if [ -n "$OLD_COMPOSE" ]; then
        echo "  cp $OLD_COMPOSE docker-compose.yml"
    fi
    echo "  printf 'PIS_VERSION=%s\\n' $OLD_VERSION > .env"
    echo "  sudo docker compose up -d --remove-orphans"
}

cleanup_tmp() {
    if [ -n "$DUMP" ]; then
        rm -f "$PIS_DIR/$DUMP.tmp"
    fi
}
trap cleanup_tmp EXIT

cd "$PIS_DIR"

step "Kiem tra"
[ -f app.env ] || die "Chua co $PIS_DIR/app.env (bi mat, tao tay mot lan, xem README muc Phat hanh)."
for f in app.env worker.env; do
    [ ! -e "$f" ] || [ "$(stat -c %a "$f")" = "600" ] || die "$f phai co quyen 600: chmod 600 $PIS_DIR/$f"
done
for f in "pis-$VERSION.tar" docker-compose.prod.yml 01-init-schemas.sql check-app-env.sh; do
    [ -f "$IN/$f" ] || die "Thieu $IN/$f"
done
for f in pis-backup.sh pis-heartbeat.sh age-recipient.txt "${BACKUP_UNITS[@]}"; do
    [ -f "$IN/backup/$f" ] || die "Thieu $IN/backup/$f"
done
grep -q '^age1' "$IN/backup/age-recipient.txt" || die "backup/age-recipient.txt khong co khoa cong khai age."
# Bien bat buoc cua ban nay (gui nhac qua Telegram, SRS R12): kiem TRUOC khi dump hay dong vao ban dang chay.
# check-app-env.sh chi in TEN bien loi, khong in gia tri.
bash "$IN/check-app-env.sh" app.env worker.env ||
    die "Sua app.env hoac worker.env trong $PIS_DIR roi phat hanh lai (README, muc Telegram, Hoi Claude va Phat hanh)."
# Gio nhac tinh tu dong ho may chu: lech gio la nhac sai gio ma khong ai biet.
[ "$(timedatectl show -p NTPSynchronized --value 2>/dev/null || true)" = "yes" ] \
    || die "Dong ho may chu chua dong bo NTP (timedatectl: System clock synchronized phai la yes). Xem README, muc Phat hanh."
sudo -v
if [ -f .env ]; then
    OLD_VERSION="$(sed -n 's/^PIS_VERSION=//p' .env)"
fi
echo "Ban moi: $VERSION; ban dang chay: ${OLD_VERSION:-(chua co)}"

step "Sao luu truoc khi phat hanh"
running=""
if [ -f docker-compose.yml ]; then
    running="$(sudo docker compose ps --status running --services 2>/dev/null || true)"
fi
if grep -qx db <<<"$running"; then
    mkdir -p backups
    DUMP="backups/pre-$VERSION-$(date +%Y%m%d-%H%M%S).dump"
    # Du lieu nhi phan KHONG di qua sudo: sudo-rs chay lenh trong terminal gia (pty), lam treo hoac hong du lieu.
    # pg_dump ghi file ben trong container, roi "compose cp" chep ra; moi exec dong stdin bang < /dev/null.
    sudo docker compose exec -T db sh -c 'pg_dump -U "$POSTGRES_USER" -d "$POSTGRES_DB" -Fc -f /tmp/pis-release.dump' < /dev/null
    # Doc lai het ban dump: migration chay roi thi day la duong lui duy nhat. "pg_restore --list" chi doc muc luc, nen
    # file hong o phan du lieu van qua duoc.
    sudo docker compose exec -T db pg_restore -f /dev/null /tmp/pis-release.dump < /dev/null \
        || die "Ban dump khong doc lai duoc, dung phat hanh."
    sudo docker compose cp db:/tmp/pis-release.dump "$DUMP.tmp"
    sudo chown "$(id -u):$(id -g)" "$DUMP.tmp"
    sudo docker compose exec -T db rm -f /tmp/pis-release.dump < /dev/null
    [ -s "$DUMP.tmp" ] || die "Ban dump rong, dung phat hanh."
    mv "$DUMP.tmp" "$DUMP"
    echo "Da dump: $DUMP ($(du -h "$DUMP" | cut -f1))"
else
    echo "Chua co CSDL dang chay (lan phat hanh dau): bo qua dump."
fi

step "Nap image ban $VERSION (app va worker)"
sudo docker load -i "$IN/pis-$VERSION.tar"
for image in "${IMAGES[@]}"; do
    sudo docker image inspect "$image:$VERSION" > /dev/null || die "Khong thay image $image:$VERSION sau khi nap."
done

step "Cai cau hinh moi"
mkdir -p init backups
# Quay lui phai tra lai ca file compose cu: ban cu co the chua co mot service (v0.7.1 chua co worker), con file moi thi
# doi image cua service do.
if [ -n "$OLD_VERSION" ] && [ -f docker-compose.yml ]; then
    OLD_COMPOSE="backups/compose-$OLD_VERSION.yml"
    cp docker-compose.yml "$OLD_COMPOSE"
fi
install -m 644 "$IN/docker-compose.prod.yml" docker-compose.yml
install -m 644 "$IN/01-init-schemas.sql" init/01-init-schemas.sql
printf 'PIS_VERSION=%s\n' "$VERSION" > .env

step "Khoi dong app (cho toi da ${HEALTH_TIMEOUT}s)"
if ! { sudo docker compose up -d app && wait_healthy app "$HEALTH_TIMEOUT"; }; then
    sudo docker compose logs --tail 80 app || true
    echo
    echo "PHAT HANH THAT BAI: app khong healthy (trang thai: ${STATUS:-khong ro})."
    print_rollback
    exit 1
fi
echo "App healthy."

step "Khoi dong worker (phan AI, cho toi da ${WORKER_TIMEOUT}s)"
# Lam sau app va tach rieng: worker hong thi web, nhac viec va Telegram van chay ban moi, chi phan AI nghi.
if sudo docker compose up -d worker && wait_healthy worker "$WORKER_TIMEOUT"; then
    echo "Worker healthy."
else
    sudo docker compose logs --tail 40 worker || true
    warn "Worker khong healthy: phan AI nghi, phan con lai van chay. Xem: sudo docker compose logs worker"
fi

step "Cai backup va heartbeat"
# /etc/pis/backup.env va /etc/pis/rclone.conf (bi mat) do ban tao tay mot lan; script nay KHONG BAO GIO ghi de.
sudo install -d -m 700 -o root -g root /etc/pis /var/backups/pis
install_root_file "$IN/backup/pis-backup.sh" /usr/local/sbin/pis-backup 755
install_root_file "$IN/backup/pis-heartbeat.sh" /usr/local/sbin/pis-heartbeat 755
install_root_file "$IN/backup/age-recipient.txt" /etc/pis/age-recipient.txt 644
for unit in "${BACKUP_UNITS[@]}"; do
    install_root_file "$IN/backup/$unit" "/etc/systemd/system/$unit" 644
done
sudo systemctl daemon-reload
sudo systemctl enable --now pis-backup.timer pis-heartbeat.timer pis-heartbeat-pause.service
if sudo test -f /etc/pis/backup.env && sudo test -f /etc/pis/rclone.conf; then
    echo "Chay thu mot lan backup..."
    if sudo systemctl start pis-backup.service; then
        echo "Backup thu: dat (tren healthchecks.io, pis-backup phai xanh)."
    else
        warn "Backup thu THAT BAI (app van chay binh thuong). Xem: sudo journalctl -u pis-backup -n 50"
    fi
else
    warn "Chua cau hinh backup: thieu /etc/pis/backup.env hoac /etc/pis/rclone.conf (xem README, muc Backup)."
fi

step "Don dep"
# Moi loai giu KEEP_IMAGES image moi nhat theo phien ban, va luon giu ban vua chay truoc do (con can de quay lui). Image
# dang chay thi Docker tu tu choi xoa.
for image in "${IMAGES[@]}"; do
    mapfile -t tags < <(sudo docker image ls "$image" --format '{{.Tag}}' | grep -v '^<none>$' | sort -V -r || true)
    for tag in "${tags[@]:KEEP_IMAGES}"; do
        if [ "$tag" != "$OLD_VERSION" ]; then
            sudo docker image rm "$image:$tag" || true
        fi
    done
done
mapfile -t dumps < <(ls -1t backups/pre-*.dump 2>/dev/null || true)
for old in "${dumps[@]:KEEP_DUMPS}"; do
    rm -f -- "$old"
done
rm -f "$IN/pis-$VERSION.tar"

step "Xong: dang chay ban $VERSION"
sudo docker compose ps
serve_status="$(sudo tailscale serve status 2>/dev/null || true)"
if ! grep -q '127.0.0.1:8080' <<<"$serve_status"; then
    echo
    echo "Chua mo ra Tailscale. Chay mot lan: sudo tailscale serve --bg 8080"
fi
for warning in "${WARNINGS[@]}"; do
    echo
    echo "CANH BAO: $warning"
done
