#!/usr/bin/env bash
# Chay tren may chu (may ao). deploy/release.ps1 chep file nay len ~/pis/incoming/ va goi:
#     bash pis/incoming/remote-release.sh <phien ban>
# Moi lan phat hanh file nay bi ghi de: khong sua tay tren may chu.
# Thu tu: kiem tra (ca app.env va dong ho, xem check-app-env.sh) -> dump CSDL (bang cau hinh CU) -> nap image -> cai cau hinh moi -> khoi dong -> cho healthy
#   -> cai backup + heartbeat (deploy/backup/) va chay thu mot lan backup -> don dep.
# Quay lui KHONG tu dong: neu migration da chay, chi doi image la chua du; script in ra cac lenh quay lui de lam tay.
set -euo pipefail

VERSION="${1:?Thieu phien ban, vi du: 0.1.0}"
PIS_DIR="$HOME/pis"
IN="$PIS_DIR/incoming"
KEEP_IMAGES=3
KEEP_DUMPS=10
HEALTH_TIMEOUT=180
BACKUP_UNITS=(pis-backup.service pis-backup.timer pis-heartbeat.service pis-heartbeat.timer pis-heartbeat-pause.service)
BACKUP_WARNING=""

DUMP=""
OLD_VERSION=""

die() { echo "LOI: $*" >&2; exit 1; }
step() { echo; echo "== $*"; }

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
        echo "  sudo docker compose cp $DUMP db:/tmp/pis-restore.dump"
        echo "  sudo docker compose exec -T db sh -c 'pg_restore -U \"\$POSTGRES_USER\" -d \"\$POSTGRES_DB\" --clean --if-exists /tmp/pis-restore.dump' < /dev/null"
    fi
    echo "  printf 'PIS_VERSION=%s\\n' $OLD_VERSION > .env"
    echo "  sudo docker compose up -d"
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
[ "$(stat -c %a app.env)" = "600" ] || die "app.env phai co quyen 600: chmod 600 $PIS_DIR/app.env"
for f in "pis-$VERSION.tar" docker-compose.prod.yml 01-init-schemas.sql check-app-env.sh; do
    [ -f "$IN/$f" ] || die "Thieu $IN/$f"
done
for f in pis-backup.sh pis-heartbeat.sh age-recipient.txt "${BACKUP_UNITS[@]}"; do
    [ -f "$IN/backup/$f" ] || die "Thieu $IN/backup/$f"
done
grep -q '^age1' "$IN/backup/age-recipient.txt" || die "backup/age-recipient.txt khong co khoa cong khai age."
# Bien bat buoc cua ban nay (gui nhac qua Telegram, SRS R12): kiem TRUOC khi dump hay dong vao ban dang chay.
# check-app-env.sh chi in TEN bien loi, khong in gia tri.
bash "$IN/check-app-env.sh" app.env || die "Sua $PIS_DIR/app.env roi phat hanh lai (README, muc Telegram va muc Phat hanh)."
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
    sudo docker compose cp db:/tmp/pis-release.dump "$DUMP.tmp"
    sudo chown "$(id -u):$(id -g)" "$DUMP.tmp"
    sudo docker compose exec -T db rm -f /tmp/pis-release.dump < /dev/null
    [ -s "$DUMP.tmp" ] || die "Ban dump rong, dung phat hanh."
    mv "$DUMP.tmp" "$DUMP"
    echo "Da dump: $DUMP ($(du -h "$DUMP" | cut -f1))"
else
    echo "Chua co CSDL dang chay (lan phat hanh dau): bo qua dump."
fi

step "Nap image pis:$VERSION"
sudo docker load -i "$IN/pis-$VERSION.tar"
sudo docker image inspect "pis:$VERSION" > /dev/null || die "Khong thay image pis:$VERSION sau khi nap."

step "Cai cau hinh moi"
mkdir -p init
install -m 644 "$IN/docker-compose.prod.yml" docker-compose.yml
install -m 644 "$IN/01-init-schemas.sql" init/01-init-schemas.sql
printf 'PIS_VERSION=%s\n' "$VERSION" > .env

step "Khoi dong"
sudo docker compose up -d

step "Cho ung dung san sang (toi da ${HEALTH_TIMEOUT}s)"
app_id="$(sudo docker compose ps -q app)"
status=""
for ((waited = 0; waited < HEALTH_TIMEOUT; waited += 5)); do
    status="$(sudo docker inspect -f '{{.State.Health.Status}}' "$app_id" 2>/dev/null || true)"
    if [ "$status" = "healthy" ]; then
        break
    fi
    sleep 5
done
if [ "$status" != "healthy" ]; then
    sudo docker compose logs --tail 80 app || true
    echo
    echo "PHAT HANH THAT BAI: app khong healthy (trang thai: ${status:-khong ro})."
    print_rollback
    exit 1
fi
echo "App healthy."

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
        BACKUP_WARNING="Backup thu THAT BAI (app van chay binh thuong). Xem: sudo journalctl -u pis-backup -n 50"
    fi
else
    BACKUP_WARNING="Chua cau hinh backup: thieu /etc/pis/backup.env hoac /etc/pis/rclone.conf (xem README, muc Backup)."
fi
if [ -n "$BACKUP_WARNING" ]; then
    echo "CANH BAO: $BACKUP_WARNING"
fi

step "Don dep"
# Giu KEEP_IMAGES image pis moi nhat theo phien ban; image dang chay thi Docker tu tu choi xoa.
mapfile -t tags < <(sudo docker image ls pis --format '{{.Tag}}' | grep -v '^<none>$' | sort -V -r || true)
for tag in "${tags[@]:KEEP_IMAGES}"; do
    sudo docker image rm "pis:$tag" || true
done
mapfile -t dumps < <(ls -1t backups/pre-*.dump 2>/dev/null || true)
for old in "${dumps[@]:KEEP_DUMPS}"; do
    rm -f -- "$old"
done
rm -f "$IN/pis-$VERSION.tar"

step "Xong: dang chay pis:$VERSION"
sudo docker compose ps
serve_status="$(sudo tailscale serve status 2>/dev/null || true)"
if ! grep -q '127.0.0.1:8080' <<<"$serve_status"; then
    echo
    echo "Chua mo ra Tailscale. Chay mot lan: sudo tailscale serve --bg 8080"
fi
if [ -n "$BACKUP_WARNING" ]; then
    echo
    echo "CANH BAO: $BACKUP_WARNING"
fi
