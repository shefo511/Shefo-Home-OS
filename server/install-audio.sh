#!/usr/bin/env bash
set -euo pipefail

BASE="/opt/shefo-core-v2"
BACKEND="$BASE/backend"
MAIN="$BACKEND/main.py"

if [[ "$(id -u)" -ne 0 ]]; then
  echo "Run with sudo: sudo bash install-audio.sh"
  exit 1
fi
if [[ ! -f "$MAIN" ]]; then
  echo "Shefo Core V2 not found at $MAIN"
  exit 1
fi

apt-get update -y
DEBIAN_FRONTEND=noninteractive apt-get install -y mpv

STAMP="$(date +%Y%m%d-%H%M%S)"
cp -a "$MAIN" "$MAIN.backup-$STAMP"

cat > "$BACKEND/audio.py" <<'PY'
import json
import mimetypes
import os
import re
import shutil
import socket
import subprocess
from pathlib import Path

from fastapi import APIRouter, Depends, HTTPException
from fastapi.responses import FileResponse
from pydantic import BaseModel, Field


class OutputRequest(BaseModel):
    output: str


class VolumeRequest(BaseModel):
    volume: int = Field(ge=0, le=100)


class PlayRequest(BaseModel):
    path: str


def register_audio_routes(app, admin_auth, base):
    router = APIRouter()
    music_dir = Path(os.getenv("SHEFO_MUSIC_DIR", "/DATA/Media/Music")).resolve()
    settings_file = Path(base) / "data" / "audio.json"
    ipc_socket = "/tmp/shefo-core-audio.sock"
    player = {"process": None}

    def read_settings():
        try:
            data = json.loads(settings_file.read_text())
        except Exception:
            data = {}
        return {"output": data.get("output", "tablet")}

    def write_settings(data):
        settings_file.parent.mkdir(parents=True, exist_ok=True)
        tmp = settings_file.with_suffix(".json.tmp")
        tmp.write_text(json.dumps(data))
        tmp.replace(settings_file)

    def resolve_track(relative):
        try:
            candidate = (music_dir / relative).resolve(strict=True)
            candidate.relative_to(music_dir)
        except (OSError, ValueError):
            raise HTTPException(404, "Audio file not found")
        if not candidate.is_file() or candidate.suffix.lower() not in {
            ".mp3", ".wav", ".ogg", ".oga", ".m4a", ".aac", ".flac",
            ".opus", ".wma", ".aiff", ".aif"
        }:
            raise HTTPException(415, "Unsupported audio file")
        return candidate

    def current_volume():
        try:
            result = subprocess.run(
                ["amixer", "get", "Master"], capture_output=True,
                text=True, timeout=3, check=True
            )
            values = re.findall(r"\[(\d{1,3})%\]", result.stdout)
            if values:
                return int(values[-1])
        except Exception:
            pass
        return 0

    def stop_player():
        proc = player.get("process")
        if proc and proc.poll() is None:
            proc.terminate()
            try:
                proc.wait(timeout=3)
            except subprocess.TimeoutExpired:
                proc.kill()
        player["process"] = None
        try:
            os.unlink(ipc_socket)
        except FileNotFoundError:
            pass

    def mpv_command(command):
        try:
            with socket.socket(socket.AF_UNIX, socket.SOCK_STREAM) as client:
                client.settimeout(2)
                client.connect(ipc_socket)
                client.sendall((json.dumps({"command": command}) + "\n").encode())
            return True
        except OSError:
            return False

    @router.get("/api/audio/library", dependencies=[Depends(admin_auth)])
    def audio_library():
        if not music_dir.is_dir():
            raise HTTPException(404, "Music directory not found")
        result = []
        for path in music_dir.rglob("*"):
            if path.is_file() and path.suffix.lower() in {
                ".mp3", ".wav", ".ogg", ".oga", ".m4a", ".aac", ".flac",
                ".opus", ".wma", ".aiff", ".aif"
            }:
                try:
                    rel = path.relative_to(music_dir).as_posix()
                    result.append({"name": path.stem, "path": rel, "size": path.stat().st_size})
                except OSError:
                    continue
                if len(result) >= 2000:
                    break
        result.sort(key=lambda item: item["name"].lower())
        return result

    @router.get("/api/audio/stream", dependencies=[Depends(admin_auth)])
    def audio_stream(path: str):
        track = resolve_track(path)
        media_type = mimetypes.guess_type(str(track))[0] or "application/octet-stream"
        return FileResponse(str(track), media_type=media_type, filename=track.name)

    @router.get("/api/audio/settings", dependencies=[Depends(admin_auth)])
    def audio_settings():
        data = read_settings()
        data["volume"] = current_volume()
        data["player_available"] = shutil.which("mpv") is not None
        return data

    @router.post("/api/audio/output", dependencies=[Depends(admin_auth)])
    def set_audio_output(data: OutputRequest):
        if data.output not in {"server", "bluetooth", "tablet"}:
            raise HTTPException(400, "Invalid audio output")
        if data.output != "server":
            stop_player()
        write_settings({"output": data.output})
        return {"ok": True, "output": data.output}

    @router.post("/api/audio/volume", dependencies=[Depends(admin_auth)])
    def set_audio_volume(data: VolumeRequest):
        try:
            subprocess.run(
                ["amixer", "sset", "Master", str(data.volume) + "%"],
                capture_output=True, text=True, timeout=4, check=True
            )
        except FileNotFoundError:
            raise HTTPException(503, "amixer is not installed")
        except subprocess.CalledProcessError as exc:
            raise HTTPException(500, (exc.stderr or exc.stdout or "Mixer error")[-300:])
        return {"ok": True, "volume": data.volume}

    @router.post("/api/audio/play", dependencies=[Depends(admin_auth)])
    def play_audio(data: PlayRequest):
        if read_settings().get("output") != "server":
            raise HTTPException(409, "Select Server speakers as audio output first")
        track = resolve_track(data.path)
        if not shutil.which("mpv"):
            raise HTTPException(503, "mpv is not installed")
        stop_player()
        try:
            player["process"] = subprocess.Popen(
                ["mpv", "--no-video", "--no-terminal", "--ao=alsa",
                 "--audio-device=alsa/default", "--input-ipc-server=" + ipc_socket,
                 str(track)],
                stdin=subprocess.DEVNULL, stdout=subprocess.DEVNULL,
                stderr=subprocess.DEVNULL, start_new_session=True
            )
        except OSError as exc:
            raise HTTPException(500, "Could not start audio player: " + str(exc))
        return {"ok": True, "playing": data.path}

    @router.post("/api/audio/pause", dependencies=[Depends(admin_auth)])
    def pause_audio():
        if not mpv_command(["cycle", "pause"]):
            raise HTTPException(409, "Server player is not running")
        return {"ok": True}

    @router.post("/api/audio/stop", dependencies=[Depends(admin_auth)])
    def stop_audio():
        stop_player()
        return {"ok": True}

    app.include_router(router)
PY

python3 - "$MAIN" <<'PY'
from pathlib import Path
import sys
p = Path(sys.argv[1])
s = p.read_text()
imp = "from audio import register_audio_routes"
if imp not in s:
    anchor = "from database import connect, init_db"
    if anchor not in s:
        raise SystemExit("Could not find Core database import; backup retained.")
    s = s.replace(anchor, anchor + "\n" + imp, 1)
call = "register_audio_routes(app, admin_auth, BASE)"
if call not in s:
    anchor = 'def esp_auth(x_esp_token: str = Header(default="")):\n    if not x_esp_token or x_esp_token != ESP_TOKEN:\n        raise HTTPException(401, "Invalid ESP token")'
    if anchor not in s:
        raise SystemExit("Could not find auth insertion point; backup retained.")
    s = s.replace(anchor, anchor + "\n\n" + call, 1)
p.write_text(s)
PY

cd "$BACKEND"
if [[ -x "$BASE/venv/bin/python" ]]; then
  "$BASE/venv/bin/python" -m py_compile "$BACKEND/audio.py" "$MAIN"
else
  python3 -m py_compile "$BACKEND/audio.py" "$MAIN"
fi

systemctl restart shefo-core-v2.service
sleep 2
curl -fsS http://127.0.0.1:8001/api/health
echo
echo "Audio API installed. Music directory: /DATA/Media/Music"
