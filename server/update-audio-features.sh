#!/usr/bin/env bash
set -Eeuo pipefail

BASE="/opt/shefo-core-v2"
BACKEND="$BASE/backend"
MAIN="$BACKEND/main.py"
SERVICE="shefo-core-v2.service"

[[ "$(id -u)" -eq 0 ]] || { echo "Run with sudo."; exit 1; }
[[ -f "$MAIN" ]] || { echo "Shefo Core V2 not found at $MAIN"; exit 1; }
systemctl cat "$SERVICE" >/dev/null

STAMP="$(date +%Y%m%d-%H%M%S)"
BACKUP="$BASE/backups/shefo-audio-$STAMP"
mkdir -p "$BACKUP"
cp -a "$MAIN" "$BACKUP/main.py"
if [[ -f "$BACKEND/audio.py" ]]; then cp -a "$BACKEND/audio.py" "$BACKUP/audio.py"; fi
SUCCESS=0
TMP_AUDIO=""

rollback() {
  local rc=$?
  if [[ -n "$TMP_AUDIO" ]]; then rm -f "$TMP_AUDIO"; fi
  if [[ "$SUCCESS" -ne 1 ]]; then
    echo "Update failed; restoring Core files from $BACKUP" >&2
    cp -a "$BACKUP/main.py" "$MAIN" || true
    if [[ -f "$BACKUP/audio.py" ]]; then cp -a "$BACKUP/audio.py" "$BACKEND/audio.py" || true; fi
    systemctl restart "$SERVICE" || true
    systemctl status "$SERVICE" --no-pager -l || true
  fi
  exit "$rc"
}
trap rollback EXIT

echo "[1/6] Installing required packages..."
apt-get update -y
DEBIAN_FRONTEND=noninteractive apt-get install -y mpv curl

echo "[2/6] Granting Core service ALSA access..."
CORE_USER="$(systemctl show -p User --value "$SERVICE" 2>/dev/null || true)"
if [[ -n "$CORE_USER" && "$CORE_USER" != "root" ]] && getent group audio >/dev/null; then
  usermod -aG audio "$CORE_USER"
fi

echo "[3/6] Downloading the matching audio backend..."
TMP_AUDIO="$(mktemp)"
curl -fsSL --retry 3 --connect-timeout 10 \
  "https://raw.githubusercontent.com/shefo511/Shefo-Home-OS/main/server/audio.py" -o "$TMP_AUDIO"

echo "[4/6] Wiring routes and validating Python..."
python3 - "$MAIN" <<'PY'
from pathlib import Path
import sys
p = Path(sys.argv[1])
s = p.read_text()
imp = "from audio import register_audio_routes"
if imp not in s:
    anchor = "from database import connect, init_db"
    if anchor not in s:
        raise SystemExit("Core import anchor not found; refusing to patch main.py")
    s = s.replace(anchor, anchor + "\n" + imp, 1)
call = "register_audio_routes(app, admin_auth, BASE)"
if call not in s:
    anchor = 'def esp_auth(x_esp_token: str = Header(default="")):\n    if not x_esp_token or x_esp_token != ESP_TOKEN:\n        raise HTTPException(401, "Invalid ESP token")'
    if anchor not in s:
        raise SystemExit("Core auth insertion point not found; refusing to patch main.py")
    s = s.replace(anchor, anchor + "\n\n" + call, 1)
p.write_text(s)
PY
install -m 0644 "$TMP_AUDIO" "$BACKEND/audio.py"
if [[ -x "$BASE/venv/bin/python" ]]; then
  "$BASE/venv/bin/python" -m pip install --disable-pip-version-check mutagen
  "$BASE/venv/bin/python" -m py_compile "$BACKEND/audio.py" "$MAIN"
else
  DEBIAN_FRONTEND=noninteractive apt-get install -y python3-mutagen
  python3 -m py_compile "$BACKEND/audio.py" "$MAIN"
fi

echo "[5/6] Restarting Shefo Core V2 (Shefo Sound System is untouched)..."
systemctl restart "$SERVICE"
for attempt in $(seq 1 30); do
  if curl -fsS --max-time 2 "http://127.0.0.1:8001/api/health" >/dev/null; then break; fi
  if [[ "$attempt" -eq 30 ]]; then
    echo "Core health check failed after restart." >&2
    journalctl -u "$SERVICE" -n 60 --no-pager || true
    exit 1
  fi
  sleep 1
done

echo "[6/6] Verifying audio API registration..."
curl -fsS --max-time 5 "http://127.0.0.1:8001/openapi.json" | python3 -c '
import json,sys
paths=json.load(sys.stdin).get("paths",{})
required={"/api/audio/library","/api/audio/library/refresh","/api/audio/settings","/api/audio/volume","/api/audio/sound","/api/audio/alarm/start","/api/audio/alarm/stop"}
missing=sorted(required-set(paths))
if missing:
    print("Missing routes:", ", ".join(missing))
    raise SystemExit(1)
print("Verified audio routes:", len(required))
'

SUCCESS=1
trap - EXIT
rm -f "$TMP_AUDIO"
echo
echo "Shefo Core audio backend updated successfully."
echo "Backup: $BACKUP"
echo "Music library cache: $BASE/data/audio-library-cache.json"
echo "ALSA alarms use the same hardware playback mixer controlled by the Home/Alarm sliders."
echo "The existing shefo-sound-system.service was not stopped or modified."
