#!/usr/bin/env bash
# PIS heartbeat (healthchecks.io, project "PIS heartbeat"). Cai vao /usr/local/sbin/pis-heartbeat boi deploy/remote-release.sh.
#   pis-heartbeat ping : GET /actuator/health tra 200 (UP) thi ping. Khong tra 200 thi KHONG ping: healthchecks bao sau thoi
#                        gian an han, nen app khoi dong lai luc phat hanh (vai giay) khong gay bao gia. Health DOWN (503)
#                        khi CSDL hong, dia day, hay bo lap lich nhac viec ket qua 5 phut (SRS R12), nen heartbeat bao ca
#                        khi app van tra trang web. Chay boi pis-heartbeat.timer.
#   pis-heartbeat pause: tam dung check khi may ao tat DUNG CACH (pis-heartbeat-pause.service, luc tat may);
#                        lan ping sau tu bat lai. Mat dien, treo may thi khong ai goi pause, nen healthchecks bao.
# Chua co cau hinh thi bo qua (thoat 0) de khong sinh loi moi 5 phut truoc khi cai backup.
set -euo pipefail

# Doi duoc qua bien moi truong CHI de chay thu; ban that dung mac dinh.
CONFIG="${PIS_BACKUP_CONFIG:-/etc/pis/backup.env}"
APP_URL="${PIS_APP_URL:-http://127.0.0.1:8080/actuator/health}"
HC_API="${PIS_HC_API:-https://healthchecks.io/api/v3}"

log() { echo "[pis-heartbeat] $*"; }

if [ ! -f "$CONFIG" ]; then
    log "Chua co $CONFIG, bo qua."
    exit 0
fi
# shellcheck source=/dev/null
. "$CONFIG"
if [ -z "${HC_HEARTBEAT_URL:-}" ]; then
    log "Chua co HC_HEARTBEAT_URL trong $CONFIG, bo qua."
    exit 0
fi

case "${1:-ping}" in
    ping)
        code="$(curl -s -o /dev/null -w '%{http_code}' -m 10 "$APP_URL" || true)"
        if [ "$code" = "200" ]; then
            curl -fsS -m 10 --retry 3 -o /dev/null "$HC_HEARTBEAT_URL"
        else
            log "Health tra ma ${code:-000}: khong ping (healthchecks se bao neu keo dai qua thoi gian an han)."
        fi
        ;;
    pause)
        [ -n "${HC_API_KEY:-}" ] || { log "Thieu HC_API_KEY trong $CONFIG: khong tam dung duoc."; exit 1; }
        uuid="${HC_HEARTBEAT_URL##*/}"
        if [[ ! "$uuid" =~ ^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$ ]]; then
            log "HC_HEARTBEAT_URL phai ket thuc bang UUID cua check."
            exit 1
        fi
        curl -fsS -m 10 --retry 2 -o /dev/null -X POST -H "X-Api-Key: $HC_API_KEY" "$HC_API/checks/$uuid/pause"
        log "Da tam dung heartbeat (may ao tat dung cach)."
        ;;
    *)
        log "Cach dung: pis-heartbeat ping|pause"
        exit 2
        ;;
esac
