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
import threading
import time
import urllib.request
import wave
from array import array
from collections.abc import Callable
from concurrent.futures import ThreadPoolExecutor
from datetime import UTC, datetime
from pathlib import Path

from ..street_guide.spoken import load_pointed_names, opened_text, spoken_text
from .burst import RATE, cut_burst
from .check import Check, Problem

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

# Says each of the texts, in order, giving a take of each, or None for one that failed.
Speak = Callable[[list[str]], list[bytes | None]]
Encode = Callable[[array], bytes]

API = "https://generativelanguage.googleapis.com/v1beta"
# How long to wait for a batch: Gemini allows a batch up to a day, though one usually takes
# minutes, and a GitHub Actions job can only run for six hours.
BATCH_HOURS = 5


class BatchFailed(Exception):
    """A batch ended without its takes: it failed, expired, was cancelled or took too long."""


class GeminiBatch:
    """Says texts with Gemini's Batch API, as audio of 16-bit mono samples at 24 kHz.

    A batch costs half as much as asking for each take on its own, and isn't held to the limit
    of about 100 requests a day. Needs GEMINI_API_KEY.
    """

    def __init__(self, sleep: Callable[[float], None] = time.sleep) -> None:
        self.sleep = sleep

    def __call__(self, texts: list[str]) -> list[bytes | None]:
        requests = [
            {"request": _speech_request(text), "metadata": {"key": str(i)}}
            for i, text in enumerate(texts)
        ]
        body = {
            "batch": {
                "display_name": "derech-agav-stories",
                "input_config": {"requests": {"requests": requests}},
            }
        }
        batch = _call(f"models/{MODEL}:batchGenerateContent", body)
        print(f"Sent {len(texts)} stories to Gemini as {batch['name']}", flush=True)
        for poll in range(BATCH_HOURS * 60 * 2):
            if batch.get("done"):
                return takes(batch, len(texts))
            if poll and poll % 10 == 0:
                print(
                    f"Still waiting for {batch['name']} after {poll // 2} minutes: "
                    f"{_progress(batch)}",
                    flush=True,
                )
            self.sleep(30)
            batch = _call(batch["name"])
        raise BatchFailed(f"{batch['name']} took more than {BATCH_HOURS} hours")


def _progress(batch: dict) -> str:
    """How far a batch has got, such as "running, 12 of 25 done"."""
    metadata = batch.get("metadata", {})
    state = metadata.get("state", "unknown").removeprefix("BATCH_STATE_").lower()
    stats = metadata.get("batchStats", {})
    count = int(stats.get("requestCount", 0))
    done = count - int(stats.get("pendingRequestCount", count))
    return f"{state}, {done} of {count} done"


def _speech_request(text: str) -> dict:
    return {
        # The style goes in its own field: the model says everything in the text.
        "contents": [{"parts": [{"text": text, "speechMetadata": {"style": STYLE}}]}],
        "generationConfig": {
            "responseModalities": ["AUDIO"],
            "speechConfig": {"voiceConfig": {"prebuiltVoiceConfig": {"voiceName": VOICE}}},
        },
    }


def _call(path: str, body: dict | None = None) -> dict:
    request = urllib.request.Request(
        f"{API}/{path}",
        json.dumps(body).encode() if body is not None else None,
        {"Content-Type": "application/json", "x-goog-api-key": os.environ["GEMINI_API_KEY"]},
    )
    with urllib.request.urlopen(request, timeout=600) as response:
        return json.load(response)


def takes(batch: dict, count: int) -> list[bytes | None]:
    """The takes of a finished batch of so many texts, in the order they were asked for.

    A text whose request failed has no take, and its error is printed.
    """
    if "response" not in batch:
        state = batch.get("metadata", {}).get("state", "unknown")
        raise BatchFailed(f"The batch ended as {state}: {batch.get('error')}")
    found: list[bytes | None] = [None] * count
    for answer in batch["response"]["inlinedResponses"]["inlinedResponses"]:
        key = int(answer["metadata"]["key"])
        if "error" in answer:
            print(f"No take of text {key}: {answer['error'].get('message')}", flush=True)
            continue
        part = answer["response"]["candidates"][0]["content"]["parts"][0]
        found[key] = base64.b64decode(part["inlineData"]["data"])
    return found


def samples(audio: bytes) -> array:
    """The samples of the audio Gemini sends: a WAV file, or bare samples.

    Read as samples, a WAV file's header would be a loud click at the start of the take.
    """
    if audio[:4] == b"RIFF":
        with wave.open(io.BytesIO(audio)) as wav:
            audio = wav.readframes(wav.getnframes())
    return array("h", audio)


def to_mp3(samples: array) -> bytes:
    """An MP3 of the samples, the original to keep, with short silences around them."""
    return _encoded(samples, ["-b:a", "64k", "-f", "mp3"])


def to_opus(samples: array) -> bytes:
    """An Opus of the samples, about a third of the MP3's size, for the app to play.

    The same samples give the same bytes, with the same ffmpeg.
    """
    return _encoded(
        samples,
        ["-c:a", "libopus", "-b:a", "24k", "-f", "ogg"]
        + ["-fflags", "+bitexact", "-flags:a", "+bitexact"],
    )


def _encoded(samples: array, options: list[str]) -> bytes:
    """The samples in the format these ffmpeg options give, with short silences around them.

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
        + [*options, "-"],
        input=samples.tobytes(),
        capture_output=True,
        check=True,
    ).stdout


RETAKES = 4
"""How many more times to take a story whose take has problems, unless told otherwise."""


def record_stories(
    en_path: Path,
    pointed_path: Path,
    recordings_path: Path,
    out_dir: Path,
    speak: Speak,
    names: list[str],
    again: bool = False,
    encode: Encode = to_mp3,
    encode_opus: Encode = to_opus,
    batch_size: int = 25,
    check: Check = lambda shown, spoken, mp3, seconds: [],
    retakes: int = RETAKES,
    now: Callable[[], datetime] = lambda: datetime.now(UTC),
) -> list[str]:
    """Record the named stories, by English or Hebrew name or ID, that have changed, or all again.

    Writes each take into out_dir as an MP3, the original, and as the smaller Opus the app plays,
    each named by its SHA-256, to be uploaded under app/audio/ on R2, and lists both in the
    recordings file, with when it was recorded, saying each story as it's done. It asks for the
    takes in batches of batch_size stories, all at once. Each take is checked against its text, as
    shown and as recorded, and a story whose take has problems is taken again, up to retakes more
    times. Of its takes, it keeps the one with the fewest problems, and lists any it still has.
    Recordings are listed by the story's ID. Returns the IDs of the stories recorded.
    """
    entries = json.loads(en_path.read_text())["entries"]
    by_name = (
        {e["he_name"]: e for e in entries}
        | {e["name"]: e for e in entries}
        | {str(e["id"]): e for e in entries}
    )
    # Each story's Hebrew heading, by its ID, to say which it's recording.
    headings = {str(e["id"]): e["he_name"] for e in entries}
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
        if again or recordings.get(str(entry["id"]), {}).get("recording_hash") != key:
            todo.append((str(entry["id"]), text, key, opened_text(entry)))

    recorded = []

    writing = threading.Lock()

    def keep(story: str, take: array, mp3: bytes, key: str, problems: list[Problem]) -> None:
        with writing:
            _keep(story, take, mp3, key, problems)

    def _keep(story: str, take: array, mp3: bytes, key: str, problems: list[Problem]) -> None:
        nonlocal recordings
        sha256 = hashlib.sha256(mp3).hexdigest()
        (out_dir / f"{sha256}.mp3").write_bytes(mp3)
        opus = encode_opus(take)
        opus_sha256 = hashlib.sha256(opus).hexdigest()
        (out_dir / f"{opus_sha256}.ogg").write_bytes(opus)
        recordings[story] = {
            "sha256": sha256,
            "opus_sha256": opus_sha256,
            "seconds": round(LEAD_SECONDS + len(take) / RATE + PAD_SECONDS, 2),
            "recording_hash": key,
            "recorded_at": now().strftime("%Y-%m-%dT%H:%M:%SZ"),
        } | ({"problems": problems} if problems else {})
        # Write after each story, so a failed run keeps what it has paid for.
        recordings = dict(sorted(recordings.items(), key=lambda item: int(item[0])))
        recordings_path.write_text(
            json.dumps({"recordings": recordings}, ensure_ascii=False, indent=2) + "\n"
        )
        print(
            f"Recorded {headings[story]}" + (f": {_said(problems)}" if problems else ""), flush=True
        )
        recorded.append(story)

    def record_batch(waiting: list[tuple[str, str, str, str]]) -> None:
        best: dict[str, tuple[list[Problem], array, bytes, str]] = {}
        for attempt in range(retakes + 1):
            audios = speak([text for _, text, _, _ in waiting])
            made = [_made(audio, encode) for audio in audios]

            # Checking a take means waiting on Gemini, so check them all at once.
            with ThreadPoolExecutor(max_workers=8) as pool:
                heard = list(
                    pool.map(
                        lambda shown, text, made: (
                            check(shown, text, made[1], len(made[0]) / RATE) if made[1] else []
                        ),
                        [shown for _, _, _, shown in waiting],
                        [text for _, text, _, _ in waiting],
                        made,
                    )
                )
            flagged = []
            for (story, text, key, shown), (take, mp3), problems in zip(
                waiting, made, heard, strict=True
            ):
                if mp3 and (story not in best or len(problems) <= len(best[story][0])):
                    best[story] = (problems, take, mp3, key)
                if story in best and best[story][0] and attempt < retakes:
                    print(f"Taking {headings[story]} again: {_said(best[story][0])}", flush=True)
                    flagged.append((story, text, key, shown))
                elif story in best:
                    problems, take, mp3, key = best.pop(story)
                    keep(story, take, mp3, key, problems)
            waiting = flagged
            if not waiting:
                break

    # Gemini can take a while to get to a batch, so send them all and wait for them together.
    batches = [todo[start : start + batch_size] for start in range(0, len(todo), batch_size)]
    if batches:
        with ThreadPoolExecutor(max_workers=len(batches)) as pool:
            list(pool.map(record_batch, batches))
    return recorded


def _made(audio: bytes | None, encode: Encode) -> tuple[array, bytes]:
    """A take of the audio, without the noise at its end, and its MP3, or nothing if it failed."""
    if audio is None:
        return array("h"), b""
    take = cut_burst(samples(audio))
    return take, encode(take)


def _said(problems: list[Problem]) -> str:
    return "; ".join(f"written {p['written']}, heard {p['heard']}" for p in problems)


def recording_hash(text: str) -> str:
    """A hash of everything a recording is made from: its text, the model, the voice and style."""
    inputs = {"text": text, "model": MODEL, "voice": VOICE, "style": STYLE}
    return hashlib.sha256(json.dumps(inputs, ensure_ascii=False).encode()).hexdigest()
