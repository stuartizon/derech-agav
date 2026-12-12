"""Recording the stories with Gemini's text to speech, for the app to play.

Each story is recorded from its spoken text, with its names in pointed Hebrew (see
`street_guide/spoken.py`), in the voice and style chosen for the app. A recording is keyed by a
hash of everything it's made from, so a story is only recorded again, which costs money, when
its text, the voice or the style changes, or when asked to, for a better take.
"""

import base64
import hashlib
import io
import json
import os
import subprocess
import time
import urllib.error
import urllib.request
import wave
from array import array
from collections.abc import Callable, Sequence
from concurrent.futures import ThreadPoolExecutor, as_completed
from datetime import UTC, datetime
from pathlib import Path

from ..street_guide.spoken import load_pointed_names, spoken_text
from .burst import RATE, cut_burst

MODEL = "gemini-3.8-flash-tts"
VOICE = "Sadaltager"
STYLE = (
    "Narrator of a walking-tour audio guide to Tel Aviv: clear, calm and warm, at an unhurried "
    "pace, in a British English accent, like a thoughtful museum audio guide. A short pause after "
    "the first sentence. Words in Hebrew letters are Hebrew names: say them as a native Israeli "
    "speaker would, then carry on in English."
)
# Silence before the first word, so a story doesn't launch straight in.
LEAD_SECONDS = 0.5
# Silence after the last word, so a story doesn't stop dead.
PAD_SECONDS = 0.5

Speak = Callable[[str], bytes]
Encode = Callable[[array], bytes]


class Busy(Exception):
    """The voice is getting too many requests, and asks to be tried again later."""


def patiently(speak: Speak, waits: Sequence[float] = (30, 60, 120, 240), sleep=time.sleep) -> Speak:
    """The voice, trying again after each of the waits, in seconds, while it says it's busy."""

    def patient(text: str) -> bytes:
        for wait in waits:
            try:
                return speak(text)
            except Busy:
                sleep(wait)
        return speak(text)

    return patient


class GeminiVoice:
    """Says text with Gemini, as audio of 16-bit mono samples at 24 kHz. Needs GEMINI_API_KEY."""

    def __call__(self, text: str) -> bytes:
        body = {
            # The style goes in its own field: the model says everything in the text.
            "contents": [{"parts": [{"text": text, "speechMetadata": {"style": STYLE}}]}],
            "generationConfig": {
                "responseModalities": ["AUDIO"],
                "speechConfig": {"voiceConfig": {"prebuiltVoiceConfig": {"voiceName": VOICE}}},
            },
        }
        request = urllib.request.Request(
            f"https://generativelanguage.googleapis.com/v1beta/models/{MODEL}:generateContent",
            json.dumps(body).encode(),
            {"Content-Type": "application/json", "x-goog-api-key": os.environ["GEMINI_API_KEY"]},
        )
        try:
            with urllib.request.urlopen(request, timeout=600) as response:
                reply = json.load(response)
        except urllib.error.HTTPError as error:
            if error.code == 429:
                raise Busy() from error
            raise
        return base64.b64decode(reply["candidates"][0]["content"]["parts"][0]["inlineData"]["data"])


def samples(audio: bytes) -> array:
    """The samples of the audio Gemini sends: a WAV file, or bare samples.

    Read as samples, a WAV file's header would be a loud click at the start of the take.
    """
    if audio[:4] == b"RIFF":
        with wave.open(io.BytesIO(audio)) as wav:
            audio = wav.readframes(wav.getnframes())
    return array("h", audio)


def to_mp3(samples: array) -> bytes:
    """An MP3 of the samples, with short silences around them.

    It fades in over the first 20 ms, as a take can start mid-word, at full volume, and out over
    the last 30 ms.
    """
    fade_from = LEAD_SECONDS + max(0.0, len(samples) / RATE - 0.03)
    return subprocess.run(
        ["ffmpeg", "-v", "error", "-f", "s16le", "-ar", str(RATE), "-ac", "1", "-i", "-"]
        + [
            "-af",
            "afade=t=in:d=0.02,"
            f"adelay=delays={LEAD_SECONDS * 1000:.0f}:all=1,"
            f"afade=t=out:st={fade_from:.3f}:d=0.03,apad=pad_dur={PAD_SECONDS}",
        ]
        + ["-b:a", "64k", "-f", "mp3", "-"],
        input=samples.tobytes(),
        capture_output=True,
        check=True,
    ).stdout


def record_stories(
    en_path: Path,
    pointed_path: Path,
    recordings_path: Path,
    out_dir: Path,
    speak: Speak,
    names: list[str],
    public_url: str,
    again: bool = False,
    encode: Encode = to_mp3,
    workers: int = 1,
    now: Callable[[], datetime] = lambda: datetime.now(UTC),
) -> list[str]:
    """Record the named stories, by English or Hebrew name, that have changed, or all of them again.

    Writes each MP3 into out_dir, named by its SHA-256, to be uploaded under app/audio/ at
    public_url, and lists it in the recordings file, with when it was recorded, saying each story
    as it's done. It records as many stories at once as there are workers. Returns the Hebrew
    names recorded.
    """
    entries = json.loads(en_path.read_text())["entries"]
    by_name = {e["he_name"]: e for e in entries} | {e["name"]: e for e in entries}
    unknown = [name for name in names if name not in by_name]
    if unknown:
        raise ValueError(f"No story called {', '.join(unknown)}")
    pointed = load_pointed_names(pointed_path)
    recordings = (
        json.loads(recordings_path.read_text())["recordings"] if recordings_path.exists() else {}
    )
    out_dir.mkdir(parents=True, exist_ok=True)

    todo = []
    for name in names:
        entry = by_name[name]
        text = spoken_text(entry, pointed)
        key = recording_hash(text)
        if again or recordings.get(entry["he_name"], {}).get("recording_hash") != key:
            todo.append((entry["he_name"], text, key))

    recorded = []
    pool = ThreadPoolExecutor(max_workers=workers)
    try:
        said = {
            pool.submit(_record, speak, encode, text): (he_name, key) for he_name, text, key in todo
        }
        for future in as_completed(said):
            he_name, key = said[future]
            take, mp3 = future.result()
            sha256 = hashlib.sha256(mp3).hexdigest()
            (out_dir / f"{sha256}.mp3").write_bytes(mp3)
            recordings[he_name] = {
                "url": f"{public_url}/app/audio/{sha256}.mp3",
                "sha256": sha256,
                "seconds": round(LEAD_SECONDS + len(take) / RATE + PAD_SECONDS, 2),
                "recording_hash": key,
                "recorded_at": now().strftime("%Y-%m-%dT%H:%M:%SZ"),
            }
            # Write after each story, so a failed run keeps what it has paid for.
            recordings = dict(sorted(recordings.items()))
            recordings_path.write_text(
                json.dumps({"recordings": recordings}, ensure_ascii=False, indent=2) + "\n"
            )
            print(f"Recorded {he_name}", flush=True)
            recorded.append(he_name)
    finally:
        # On a failure or Ctrl-C, don't start the stories still waiting.
        pool.shutdown(cancel_futures=True)
    order = [he_name for he_name, _, _ in todo]
    return sorted(recorded, key=order.index)


def _record(speak: Speak, encode: Encode, text: str) -> tuple[array, bytes]:
    """A take of the text, without the noise at its end, and its MP3."""
    take = cut_burst(samples(speak(text)))
    return take, encode(take)


def recording_hash(text: str) -> str:
    """A hash of everything a recording is made from: its text, the model, the voice and style."""
    inputs = {"text": text, "model": MODEL, "voice": VOICE, "style": STYLE}
    return hashlib.sha256(json.dumps(inputs, ensure_ascii=False).encode()).hexdigest()
