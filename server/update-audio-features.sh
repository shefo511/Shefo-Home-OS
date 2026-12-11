#!/usr/bin/env bash
set -euo pipefail
BASE=/opt/shefo-core-v2
BACKEND="$BASE/backend"
MAIN="$BACKEND/main.py"
[[ "$(id -u)" -eq 0 ]] || { echo "Run with sudo"; exit 1; }
[[ -f "$MAIN" ]] || { echo "Shefo Core V2 not found"; exit 1; }
CORE_USER="$(systemctl show -p User --value shefo-core-v2.service 2>/dev/null || true)"
if [[ -n "$CORE_USER" && "$CORE_USER" != "root" ]] && getent group audio >/dev/null; then
  usermod -aG audio "$CORE_USER"
  echo "Granted $CORE_USER access to the ALSA audio group."
fi
apt-get update -y
DEBIAN_FRONTEND=noninteractive apt-get install -y mpv
STAMP="$(date +%Y%m%d-%H%M%S)"
cp -a "$MAIN" "$MAIN.backup-$STAMP"
if [[ -f "$BACKEND/audio.py" ]]; then cp -a "$BACKEND/audio.py" "$BACKEND/audio.py.backup-$STAMP"; fi
curl -fsSL https://raw.githubusercontent.com/shefo511/Shefo-Home-OS/main/server/audio.py -o "$BACKEND/audio.py"
python3 - "$MAIN" <<'PY'
from pathlib import Path
import sys
p=Path(sys.argv[1]); s=p.read_text()
imp="from audio import register_audio_routes"
if imp not in s:
    anchor="from database import connect, init_db"
    if anchor not in s: raise SystemExit("Core import anchor not found; backup retained")
    s=s.replace(anchor,anchor+"\n"+imp,1)
call="register_audio_routes(app, admin_auth, BASE)"
if call not in s:
    anchor='def esp_auth(x_esp_token: str = Header(default="")):\n    if not x_esp_token or x_esp_token != ESP_TOKEN:\n        raise HTTPException(401, "Invalid ESP token")'
    if anchor not in s: raise SystemExit("Core auth anchor not found; backup retained")
    s=s.replace(anchor,anchor+"\n\n"+call,1)
p.write_text(s)
PY
if [[ -x "$BASE/venv/bin/python" ]]; then
  "$BASE/venv/bin/python" -m pip install --disable-pip-version-check mutagen
  "$BASE/venv/bin/python" -m py_compile "$BACKEND/audio.py" "$MAIN"
else
  apt-get update -y
  DEBIAN_FRONTEND=noninteractive apt-get install -y python3-mutagen
  python3 -m py_compile "$BACKEND/audio.py" "$MAIN"
fi
systemctl restart shefo-core-v2.service
for attempt in $(seq 1 30); do
  if curl -fsS --max-time 2 http://127.0.0.1:8001/api/health; then
    break
  fi
  if [[ "$attempt" -eq 30 ]]; then
    echo "Shefo Core did not become healthy within 30 seconds." >&2
    systemctl status shefo-core-v2.service --no-pager -l || true
    journalctl -u shefo-core-v2.service -n 40 --no-pager || true
    exit 1
  fi
  sleep 1
done
echo
echo "Audio metadata, artwork lookup, seek and state APIs installed."
echo "ALSA volume now targets a hardware playback mixer on the physical sound card; diagnostics: GET /api/audio/diagnostics."
