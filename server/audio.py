import json
import mimetypes
import os
import re
import shutil
import socket
import subprocess
import time
import hashlib
import urllib.parse
import urllib.request
import wave
import struct
import math
import threading
from pathlib import Path

from fastapi import APIRouter, Depends, HTTPException
from fastapi.responses import FileResponse, Response
from pydantic import BaseModel, Field


class OutputRequest(BaseModel):
    output: str


class VolumeRequest(BaseModel):
    volume: int = Field(ge=0, le=100)


class PlayRequest(BaseModel):
    path: str
    position: float = Field(default=0, ge=0)


class SeekRequest(BaseModel):
    position: float = Field(ge=0)


class SoundPresetRequest(BaseModel):
    preset: str


def register_audio_routes(app, admin_auth, base):
    router = APIRouter()
    music_dir = Path(os.getenv("SHEFO_MUSIC_DIR", "/DATA/Media/Music")).resolve()
    settings_file = Path(base) / "data" / "audio.json"
    ipc_socket = "/tmp/shefo-core-audio.sock"
    player = {"process": None}
    alarm_player = {"process": None}
    alarm_restore = {"path": "", "position": 0, "paused": False}
    library_cache_file = Path(base) / "data" / "audio-library-cache.json"
    library_cache = {"items": None, "scanned_at": 0}
    library_lock = threading.Lock()

    def read_settings():
        try:
            data = json.loads(settings_file.read_text())
        except Exception:
            data = {}
        return {"output": data.get("output", "tablet"), "preset": data.get("preset", "balanced") }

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

    def run_amixer(args, timeout=4):
        return subprocess.run(["amixer"] + args, capture_output=True, text=True,
                              timeout=timeout, check=True)

    def mixer_controls(card):
        try:
            result = run_amixer(["-c", str(card), "scontrols"], timeout=3)
            return re.findall(r"Simple mixer control '([^']+)'", result.stdout)
        except Exception:
            return []

    def mixer_control_info(card, control):
        try:
            return run_amixer(["-c", str(card), "sget", control], timeout=3).stdout
        except Exception:
            return ""

    def is_playback_volume(card, control):
        info = mixer_control_info(card, control)
        match = re.search(r"(?im)^\s*Capabilities:\s*(.*)$", info)
        capabilities = match.group(1).lower() if match else ""
        return "pvolume" in capabilities and re.search(r"Playback", info, re.I) is not None

    def active_mixer_target():
        preferred = ("Master", "Speaker", "Headphone", "PCM", "Front", "Digital", "Line")
        for card in range(8):
            names = mixer_controls(card)
            ordered = [name for name in preferred if name in names]
            ordered += [name for name in names if name not in ordered]
            for name in ordered:
                if is_playback_volume(card, name):
                    return card, name
        return None, None

    def active_mixer_control():
        _, control = active_mixer_target()
        return control

    def mixer_read(card=None, control=None):
        if card is None or control is None:
            card, control = active_mixer_target()
        if card is None or control is None:
            return None, "No hardware playback volume control found"
        try:
            result = run_amixer(["-c", str(card), "sget", control], timeout=3)
            values = re.findall(r"\[(\d{1,3})%\]", result.stdout)
            if values:
                return int(values[-1]), result.stdout.strip()
        except Exception:
            pass
        return None, ""

    def current_volume():
        card, control = active_mixer_target()
        value, _ = mixer_read(card, control)
        return value if value is not None else 0

    def mixer_diagnostics():
        cards = []
        for card in range(8):
            names = mixer_controls(card)
            if not names:
                continue
            details = []
            for name in names:
                info = mixer_control_info(card, name)
                details.append({"name": name, "playback_volume": is_playback_volume(card, name),
                                "details": info[:1800]})
            cards.append({"card": card, "controls": details})
        try:
            default_controls = run_amixer(["-D", "default", "scontrols"], timeout=3).stdout
        except Exception as exc:
            default_controls = str(exc)
        try:
            playback_devices = subprocess.run(["aplay", "-L"], capture_output=True, text=True,
                                              timeout=4).stdout[:8000]
        except Exception as exc:
            playback_devices = str(exc)
        try:
            pcm_map = Path("/proc/asound/pcm").read_text()[:8000]
        except Exception:
            pcm_map = ""
        card, control = active_mixer_target()
        return {"selected_card": card, "selected_control": control, "cards": cards,
                "default_controls": default_controls, "aplay_devices": playback_devices,
                "pcm_map": pcm_map}

    # Conservative 5-band profiles. A fixed -3 dB preamp leaves headroom
    # before positive EQ bands to reduce digital clipping.
    SOUND_PRESETS = {
        "balanced": (0, 0, 0, 0, 0),
        "standard": (1.0, 0.5, 0, 0.5, 0),
        "bass": (2.5, 1.5, 0, 0, -0.5),
        "deep_bass": (3.0, 1.0, -0.5, 0, -1.0),
        "vocal": (-1.0, -0.5, 1.5, 2.0, 1.0),
        "clear": (-1.0, 0, 1.0, 1.5, 1.5),
        "treble": (-1.0, -0.5, 0, 2.0, 2.5),
        "jazz": (1.0, 1.0, 0, 1.0, 1.5),
        "classical": (1.0, 0, 0, 1.0, 1.5),
        "acoustic": (0.5, 0, 1.0, 1.5, 1.0),
        "cinema": (2.0, 0, 1.0, 1.5, 0.5),
        "night": (0, -1.0, 1.0, 0, 0),
    }
    SOUND_FREQUENCIES = (60, 250, 1000, 4000, 12000)

    def sound_filter(preset):
        gains = SOUND_PRESETS.get(preset)
        if gains is None:
            raise HTTPException(400, "Unknown sound preset")
        if preset == "balanced":
            return ""
        filters = ["volume=volume=-3dB"]
        for frequency, gain in zip(SOUND_FREQUENCIES, gains):
            if gain:
                filters.append("equalizer=f=%d:t=q:w=1:g=%s" % (frequency, gain))
        return "lavfi=[" + ",".join(filters) + "]"

    def sound_filter_args():
        preset = read_settings().get("preset", "balanced")
        value = sound_filter(preset)
        return ["--af=" + value] if value else []

    def mpv_command(command, request_id=1):
        try:
            with socket.socket(socket.AF_UNIX, socket.SOCK_STREAM) as client:
                client.settimeout(2)
                client.connect(ipc_socket)
                payload = {"command": command, "request_id": request_id}
                client.sendall((json.dumps(payload) + "\n").encode())
                data = b""
                while b"\n" not in data and len(data) < 65536:
                    chunk = client.recv(4096)
                    if not chunk:
                        break
                    data += chunk
                if not data:
                    return {}
                return json.loads(data.split(b"\n", 1)[0].decode("utf-8"))
        except (OSError, ValueError):
            return {}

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

    def track_metadata(path):
        result = {"title": path.stem, "artist": "", "album": "", "duration": 0}
        try:
            from mutagen import File as MutagenFile
            media = MutagenFile(str(path), easy=True)
            if media:
                result["title"] = (media.get("title") or [path.stem])[0]
                result["artist"] = (media.get("artist") or [""])[0]
                result["album"] = (media.get("album") or [""])[0]
                result["duration"] = int(getattr(media.info, "length", 0) or 0)
        except Exception:
            pass
        return result

    def scan_music_library():
        if not music_dir.is_dir():
            raise HTTPException(404, "Music directory not found")
        result = []
        extensions = {".mp3", ".wav", ".ogg", ".oga", ".m4a", ".aac", ".flac",
                      ".opus", ".wma", ".aiff", ".aif"}
        for path in music_dir.rglob("*"):
            if path.is_file() and path.suffix.lower() in extensions:
                try:
                    rel = path.relative_to(music_dir).as_posix()
                    stat = path.stat()
                    item = {"name": path.stem, "path": rel, "size": stat.st_size,
                            "mtime": int(stat.st_mtime)}
                    item.update(track_metadata(path))
                    result.append(item)
                except OSError:
                    continue
                if len(result) >= 2000:
                    break
        result.sort(key=lambda item: item.get("title", item["name"]).lower())
        library_cache_file.parent.mkdir(parents=True, exist_ok=True)
        payload = {"scanned_at": int(time.time()), "items": result}
        tmp = library_cache_file.with_suffix(".tmp")
        tmp.write_text(json.dumps(payload, ensure_ascii=False))
        tmp.replace(library_cache_file)
        library_cache["items"] = result
        library_cache["scanned_at"] = payload["scanned_at"]
        return result

    def get_music_library():
        with library_lock:
            if library_cache["items"] is not None:
                return library_cache["items"]
            try:
                saved = json.loads(library_cache_file.read_text())
                if isinstance(saved.get("items"), list):
                    library_cache["items"] = saved["items"]
                    library_cache["scanned_at"] = int(saved.get("scanned_at", 0))
                    return library_cache["items"]
            except Exception:
                pass
            return scan_music_library()

    @router.get("/api/audio/library", dependencies=[Depends(admin_auth)])
    def audio_library():
        return get_music_library()

    @router.post("/api/audio/library/refresh", dependencies=[Depends(admin_auth)])
    def refresh_audio_library():
        with library_lock:
            library_cache["items"] = None
            items = scan_music_library()
        return {"ok": True, "count": len(items), "scanned_at": library_cache["scanned_at"]}

    @router.get("/api/audio/art", dependencies=[Depends(admin_auth)])
    def audio_art(path: str):
        track = resolve_track(path)
        try:
            from mutagen import File as MutagenFile
            media = MutagenFile(str(track))
            pictures = getattr(media, "pictures", None) if media else None
            if pictures:
                return Response(content=pictures[0].data, media_type=pictures[0].mime or "image/jpeg")
            tags = getattr(media, "tags", None) if media else None
            if tags:
                for key in ("APIC:", "covr"):
                    value = tags.get(key)
                    if value:
                        art = value[0] if isinstance(value, list) else value
                        data = art.data if hasattr(art, "data") else bytes(art)
                        mime = getattr(art, "mime", "image/jpeg")
                        return Response(content=data, media_type=mime)
        except Exception:
            pass
        for candidate in (track.parent / "cover.jpg", track.parent / "cover.png",
                          track.parent / "folder.jpg", track.parent / "folder.png"):
            if candidate.is_file():
                return FileResponse(str(candidate))
        try:
            from mutagen import File as MutagenFile
            media = MutagenFile(str(track), easy=True)
            title = (media.get("title") or [track.stem])[0] if media else track.stem
            artist = (media.get("artist") or [""])[0] if media else ""
            term = " ".join(x for x in (artist, title) if x).strip()
            if term:
                cache_dir = Path(base) / "data" / "artwork_cache"
                cache_dir.mkdir(parents=True, exist_ok=True)
                cache_file = cache_dir / (hashlib.sha256(str(track).encode("utf-8")).hexdigest() + ".jpg")
                if cache_file.is_file() and cache_file.stat().st_size > 1024:
                    return FileResponse(str(cache_file), media_type="image/jpeg")
                search_url = "https://itunes.apple.com/search?" + urllib.parse.urlencode({"term": term, "entity": "song", "limit": 1})
                request = urllib.request.Request(search_url, headers={"User-Agent": "ShefoHomeOS/1.0"})
                with urllib.request.urlopen(request, timeout=5) as response:
                    search = json.loads(response.read(512 * 1024).decode("utf-8"))
                results = search.get("results") or []
                if results:
                    art_url = results[0].get("artworkUrl100", "").replace("100x100bb", "600x600bb")
                    if art_url:
                        image_request = urllib.request.Request(art_url, headers={"User-Agent": "ShefoHomeOS/1.0"})
                        with urllib.request.urlopen(image_request, timeout=6) as response:
                            image_data = response.read(5 * 1024 * 1024)
                        if len(image_data) > 1024:
                            cache_file.write_bytes(image_data)
                            return FileResponse(str(cache_file), media_type="image/jpeg")
        except Exception:
            pass
        raise HTTPException(404, "No embedded, folder or online artwork found")

    @router.get("/api/audio/stream", dependencies=[Depends(admin_auth)])
    def audio_stream(path: str):
        track = resolve_track(path)
        media_type = mimetypes.guess_type(str(track))[0] or "application/octet-stream"
        return FileResponse(str(track), media_type=media_type, filename=track.name)

    @router.get("/api/audio/settings", dependencies=[Depends(admin_auth)])
    def audio_settings():
        data = read_settings()
        card, control = active_mixer_target()
        volume, _ = mixer_read(card, control)
        data["volume"] = volume if volume is not None else 0
        data["volume_control"] = control or ""
        data["volume_card"] = card
        data["mixer_controls"] = mixer_controls(card) if card is not None else []
        data["server_timestamp"] = time.time()
        data["player_available"] = shutil.which("mpv") is not None
        return data

    @router.get("/api/audio/sound", dependencies=[Depends(admin_auth)])
    def get_sound_preset():
        preset = read_settings().get("preset", "balanced")
        if preset not in SOUND_PRESETS:
            preset = "balanced"
        return {"preset": preset, "presets": list(SOUND_PRESETS.keys()),
                "applies_to": "server"}

    @router.post("/api/audio/sound", dependencies=[Depends(admin_auth)])
    def set_sound_preset(data: SoundPresetRequest):
        if data.preset not in SOUND_PRESETS:
            raise HTTPException(400, "Unknown sound preset")
        filt = sound_filter(data.preset)
        proc = player.get("process")
        if proc and proc.poll() is None:
            result = mpv_command(["af", "set", filt])
            if result.get("error") not in (None, "success"):
                raise HTTPException(409, "The current player could not apply this EQ profile")
        settings = read_settings()
        settings["preset"] = data.preset
        write_settings(settings)
        return {"ok": True, "preset": data.preset, "applied_live": bool(proc and proc.poll() is None)}

    @router.get("/api/audio/state", dependencies=[Depends(admin_auth)])
    def audio_state():
        proc = player.get("process")
        if not proc or proc.poll() is not None:
            return {"playing": False, "position": 0, "duration": 0, "path": ""}
        pos = mpv_command(["get_property", "time-pos"], 10).get("data") or 0
        duration = mpv_command(["get_property", "duration"], 11).get("data") or 0
        paused = mpv_command(["get_property", "pause"], 12).get("data")
        filename = mpv_command(["get_property", "path"], 13).get("data") or ""
        return {"playing": not bool(paused), "position": int(float(pos) * 1000),
                "duration": int(float(duration) * 1000), "path": str(filename)}

    @router.post("/api/audio/output", dependencies=[Depends(admin_auth)])
    def set_audio_output(data: OutputRequest):
        if data.output not in {"server", "bluetooth", "tablet"}:
            raise HTTPException(400, "Invalid audio output")
        if data.output != "server":
            stop_player()
            stop_alarm_player()
        settings = read_settings()
        settings["output"] = data.output
        write_settings(settings)
        return {"ok": True, "output": data.output}

    def stop_alarm_player():
        proc = alarm_player.get("process")
        if proc and proc.poll() is None:
            proc.terminate()
            try:
                proc.wait(timeout=2)
            except subprocess.TimeoutExpired:
                proc.kill()
        alarm_player["process"] = None

    @router.post("/api/audio/alarm/start", dependencies=[Depends(admin_auth)])
    def start_alarm_audio():
        if read_settings().get("output") != "server":
            raise HTTPException(409, "Select Server speakers before starting a server alarm")
        if not shutil.which("mpv"):
            raise HTTPException(503, "mpv is not installed")
        stop_alarm_player()
        # Preserve the current server track so the alarm can temporarily take the ALSA device.
        state = audio_state()
        alarm_restore["path"] = state.get("path", "")
        alarm_restore["position"] = int(state.get("position", 0) / 1000)
        alarm_restore["paused"] = not bool(state.get("playing", False))
        stop_player()
        tone_file = Path(base) / "data" / "shefo-alarm-tone.wav"
        tone_file.parent.mkdir(parents=True, exist_ok=True)
        if not tone_file.is_file():
            rate = 22050
            with wave.open(str(tone_file), "wb") as wav:
                wav.setnchannels(1); wav.setsampwidth(2); wav.setframerate(rate)
                frames = bytearray()
                for n in range(rate * 3):
                    t = n / float(rate)
                    sample = int(7000 * math.sin(2 * math.pi * 880 * t)) if (t % 1.5) < 0.8 else 0
                    frames.extend(struct.pack("<h", sample))
                wav.writeframes(bytes(frames))
        try:
            alarm_player["process"] = subprocess.Popen(
                ["mpv", "--no-video", "--no-terminal", "--ao=alsa",
                 "--audio-device=alsa/default", "--loop-file=inf", str(tone_file)],
                stdin=subprocess.DEVNULL, stdout=subprocess.DEVNULL,
                stderr=subprocess.DEVNULL, start_new_session=True)
        except OSError as exc:
            raise HTTPException(500, "Could not start ALSA alarm: " + str(exc))
        return {"ok": True, "output": "server", "volume": current_volume()}

    @router.post("/api/audio/alarm/stop", dependencies=[Depends(admin_auth)])
    def stop_alarm_audio():
        stop_alarm_player()
        restore_path = alarm_restore.get("path", "")
        if restore_path and read_settings().get("output") == "server":
            try:
                track = resolve_track(restore_path)
                args = ["mpv", "--no-video", "--no-terminal", "--ao=alsa",
                        "--audio-device=alsa/default", "--input-ipc-server=" + ipc_socket,
                        "--start=" + str(max(0, alarm_restore.get("position", 0)))] + sound_filter_args() + [str(track)]
                player["process"] = subprocess.Popen(args, stdin=subprocess.DEVNULL,
                    stdout=subprocess.DEVNULL, stderr=subprocess.DEVNULL, start_new_session=True)
                if alarm_restore.get("paused"):
                    time.sleep(0.25)
                    mpv_command(["set_property", "pause", True], 21)
            except Exception:
                player["process"] = None
        alarm_restore.update({"path": "", "position": 0, "paused": False})
        return {"ok": True}

    @router.get("/api/audio/diagnostics", dependencies=[Depends(admin_auth)])
    def audio_diagnostics():
        return mixer_diagnostics()

    @router.post("/api/audio/volume", dependencies=[Depends(admin_auth)])
    def set_audio_volume(data: VolumeRequest):
        card, control = active_mixer_target()
        if card is None or control is None:
            details = mixer_diagnostics()
            raise HTTPException(503, "No playback mixer control detected. Diagnostics: " + json.dumps(details)[:2500])
        try:
            run_amixer(["-c", str(card), "sset", control, str(data.volume) + "%", "unmute"], timeout=4)
            actual, raw = mixer_read(card, control)
            if actual is None:
                raise HTTPException(500, "ALSA card " + str(card) + " / " + control + " read-back failed")
            if abs(actual-data.volume) > 2:
                raise HTTPException(409, "ALSA card " + str(card) + " / " + control +
                                    " stayed at " + str(actual) + "% after requesting " + str(data.volume) + "%")
        except FileNotFoundError:
            raise HTTPException(503, "amixer is not installed")
        except subprocess.CalledProcessError as exc:
            detail = (exc.stderr or exc.stdout or str(exc) or "Mixer error")[-500:]
            raise HTTPException(500, detail)
        return {"ok": True, "volume": actual, "control": control,
                "card": card, "verified": True}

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
                 "--start=" + str(data.position)] + sound_filter_args() + [str(track)],
                stdin=subprocess.DEVNULL, stdout=subprocess.DEVNULL,
                stderr=subprocess.DEVNULL, start_new_session=True)
        except OSError as exc:
            raise HTTPException(500, "Could not start audio player: " + str(exc))
        return {"ok": True, "playing": data.path}

    @router.post("/api/audio/pause", dependencies=[Depends(admin_auth)])
    def pause_audio():
        result = mpv_command(["set_property", "pause", True])
        if result.get("error") != "success":
            raise HTTPException(409, "Server player is not running")
        return {"ok": True}

    @router.post("/api/audio/resume", dependencies=[Depends(admin_auth)])
    def resume_audio():
        result = mpv_command(["set_property", "pause", False])
        if result.get("error") not in (None, "success"):
            raise HTTPException(409, "Server player is not running")
        return {"ok": True}

    @router.post("/api/audio/seek", dependencies=[Depends(admin_auth)])
    def seek_audio(data: SeekRequest):
        result = mpv_command(["seek", data.position, "absolute"])
        if result.get("error") not in (None, "success"):
            raise HTTPException(409, "Server player is not running")
        return {"ok": True}

    @router.post("/api/audio/stop", dependencies=[Depends(admin_auth)])
    def stop_audio():
        stop_player()
        return {"ok": True}

    app.include_router(router)
