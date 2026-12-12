"""Tests for recording the stories with Gemini, and for cutting the noise at the end of a take."""

import hashlib
import io
import json
import math
import subprocess
import threading
import wave
from array import array
from datetime import UTC, datetime
from pathlib import Path

import pytest

from derech_agav_pipeline.recordings.burst import RATE, cut_burst
from derech_agav_pipeline.recordings.record import (
    Busy,
    patiently,
    record_stories,
    samples,
    to_mp3,
)

WINDOW = RATE // 50  # 20 ms


def sound(level: int, windows: int) -> array:
    """A square wave as loud as level, for so many 20 ms windows."""
    return array("h", [level, -level] * (WINDOW * windows // 2))


def test_cuts_a_burst_straight_after_the_last_word() -> None:
    take = sound(2000, 50) + sound(12000, 10)
    assert cut_burst(take) == sound(2000, 49)


def test_cuts_a_burst_after_a_pause_and_the_silence_after_it() -> None:
    take = sound(2000, 50) + sound(0, 10) + sound(12000, 10) + sound(0, 5)
    assert len(cut_burst(take)) <= len(sound(2000, 50) + sound(0, 10))
    assert cut_burst(take)[: len(sound(2000, 50))] == sound(2000, 50)


def test_keeps_a_take_with_no_burst_and_trims_its_silence() -> None:
    take = sound(2000, 50) + sound(0, 10)
    assert cut_burst(take) == sound(2000, 50)


def test_keeps_a_loud_word_too_short_to_be_a_burst() -> None:
    take = sound(2000, 50) + sound(12000, 2)
    assert cut_burst(take) == take


def test_reads_the_samples_of_a_wav_file_without_its_header() -> None:
    # Gemini sends a WAV file: read as samples, its header would be a loud click at the start.
    take = sound(2000, 5)
    wav = io.BytesIO()
    with wave.open(wav, "wb") as out:
        out.setnchannels(1)
        out.setsampwidth(2)
        out.setframerate(RATE)
        out.writeframes(take.tobytes())
    assert samples(wav.getvalue()) == take


def test_reads_bare_samples_as_they_are() -> None:
    take = sound(2000, 5)
    assert samples(take.tobytes()) == take


def tone() -> array:
    """A second of a 200 Hz tone, low enough for an MP3 to keep, loud from its first sample."""
    return array("h", (round(8000 * math.sin(i * 2 * math.pi * 200 / RATE)) for i in range(RATE)))


def heard(mp3: bytes) -> array:
    decoded = subprocess.run(
        ["ffmpeg", "-v", "error", "-i", "-", "-f", "s16le", "-ac", "1", "-ar", str(RATE), "-"],
        input=mp3,
        capture_output=True,
        check=True,
    ).stdout
    return array("h", decoded)


def test_an_mp3_starts_and_ends_with_half_a_second_of_silence() -> None:
    sound = heard(to_mp3(tone()))
    loud = [i for i, x in enumerate(sound) if abs(x) > 1000]
    assert loud[0] / RATE == pytest.approx(0.5, abs=0.07)
    assert (len(sound) - loud[-1]) / RATE == pytest.approx(0.5, abs=0.07)


def test_an_mp3_fades_in_so_a_take_that_starts_loud_does_not_burst_in() -> None:
    sound = heard(to_mp3(tone()))
    start = next(i for i, x in enumerate(sound) if abs(x) > 100)
    assert max(abs(x) for x in sound[start : start + RATE // 200]) < 4000


RACHEL = {
    "he_name": "רחל",
    "name": "Rachel",
    "text": "Rachel settled in Rehovot.",
    "opening": "Rachel Street is named for a poet.",
    "replaces": "",
}
SHABAZI = {
    "he_name": "שבזי, שלום",
    "name": "Shalom Shabazi",
    "text": "He was born in Shabaz.",
    "opening": "Shabazi Street.",
    "replaces": "",
}
POINTED = {"Rachel": "רָחֵל", "Rehovot": None}
URL = "https://audio.example"
NOW = datetime(2026, 12, 12, 7, 41, 5, 123456, tzinfo=UTC)


class FakeVoice:
    def __init__(self) -> None:
        self.said: list[str] = []

    def __call__(self, text: str) -> bytes:
        self.said.append(text)
        return (sound(2000, 50) + sound(12000, 10)).tobytes()


def fake_mp3(samples: array) -> bytes:
    return samples.tobytes()


def record(
    tmp_path: Path, voice: FakeVoice, names: list[str], again: bool = False, workers: int = 1
) -> list[str]:
    en, pointed = tmp_path / "en.json", tmp_path / "pointed.json"
    if not en.exists():
        en.write_text(json.dumps({"entries": [RACHEL, SHABAZI]}, ensure_ascii=False))
        pointed.write_text(json.dumps(POINTED, ensure_ascii=False))
    made, out = tmp_path / "made.json", tmp_path / "out"
    return record_stories(
        en,
        pointed,
        made,
        out,
        voice,
        names,
        URL,
        again,
        encode=fake_mp3,
        workers=workers,
        now=lambda: NOW,
    )


def test_records_the_spoken_text_and_lists_the_recording(tmp_path: Path) -> None:
    voice = FakeVoice()
    assert record(tmp_path, voice, ["Rachel"]) == ["רחל"]

    assert voice.said == ["רָחֵל Street is named for a poet. רָחֵל settled in Rehovot."]
    mp3 = sound(2000, 49).tobytes()
    sha256 = hashlib.sha256(mp3).hexdigest()
    assert (tmp_path / "out" / f"{sha256}.mp3").read_bytes() == mp3
    listed = json.loads((tmp_path / "made.json").read_text())["recordings"]
    assert list(listed) == ["רחל"]
    assert listed["רחל"]["url"] == f"{URL}/app/audio/{sha256}.mp3"
    assert listed["רחל"]["sha256"] == sha256
    assert listed["רחל"]["seconds"] == pytest.approx(0.5 + 49 / 50 + 0.5)
    assert listed["רחל"]["recording_hash"]
    assert listed["רחל"]["recorded_at"] == "2026-12-12T07:41:05Z"


def test_finds_stories_by_hebrew_or_english_name(tmp_path: Path) -> None:
    assert record(tmp_path, FakeVoice(), ["שבזי, שלום", "Rachel"]) == ["שבזי, שלום", "רחל"]


def test_fails_on_a_story_it_does_not_know(tmp_path: Path) -> None:
    with pytest.raises(ValueError, match="Rahel"):
        record(tmp_path, FakeVoice(), ["Rahel"])


def test_does_not_record_an_unchanged_story_again(tmp_path: Path) -> None:
    record(tmp_path, FakeVoice(), ["Rachel"])
    voice = FakeVoice()
    assert record(tmp_path, voice, ["Rachel", "Shalom Shabazi"]) == ["שבזי, שלום"]
    assert voice.said == ["Shabazi Street. He was born in Shabaz."]
    assert list(json.loads((tmp_path / "made.json").read_text())["recordings"]) == [
        "רחל",
        "שבזי, שלום",
    ]


def test_records_a_story_again_when_its_text_changes(tmp_path: Path) -> None:
    record(tmp_path, FakeVoice(), ["Rachel"])
    (tmp_path / "pointed.json").write_text(json.dumps({"Rachel": "רָחֵל", "Rehovot": "רְחוֹבוֹת"}))
    assert record(tmp_path, FakeVoice(), ["Rachel"]) == ["רחל"]


def test_records_a_story_again_when_asked(tmp_path: Path) -> None:
    record(tmp_path, FakeVoice(), ["Rachel"])
    assert record(tmp_path, FakeVoice(), ["Rachel"], again=True) == ["רחל"]


class TogetherVoice(FakeVoice):
    """A voice that only answers once two stories are being said at the same time."""

    def __init__(self) -> None:
        super().__init__()
        self.both = threading.Barrier(2, timeout=5)

    def __call__(self, text: str) -> bytes:
        self.both.wait()
        return super().__call__(text)


def test_records_several_stories_at_once(tmp_path: Path) -> None:
    names = ["Rachel", "Shalom Shabazi"]
    assert record(tmp_path, TogetherVoice(), names, workers=2) == ["רחל", "שבזי, שלום"]
    listed = json.loads((tmp_path / "made.json").read_text())["recordings"]
    assert list(listed) == ["רחל", "שבזי, שלום"]


def test_says_each_story_as_it_is_recorded(
    tmp_path: Path, capsys: pytest.CaptureFixture[str]
) -> None:
    record(tmp_path, FakeVoice(), ["Rachel", "Shalom Shabazi"])
    assert capsys.readouterr().out.splitlines() == ["Recorded רחל", "Recorded שבזי, שלום"]


def busy_then(answer: bytes, times: int):
    calls = []

    def speak(text: str) -> bytes:
        calls.append(text)
        if len(calls) <= times:
            raise Busy()
        return answer

    return speak


def test_waits_and_tries_again_while_the_voice_is_busy() -> None:
    waited: list[float] = []
    speak = patiently(busy_then(b"take", 2), waits=[10, 20, 40], sleep=waited.append)
    assert speak("Hello") == b"take"
    assert waited == [10, 20]


def test_gives_up_when_the_voice_stays_busy() -> None:
    waited: list[float] = []
    speak = patiently(busy_then(b"take", 3), waits=[10, 20], sleep=waited.append)
    with pytest.raises(Busy):
        speak("Hello")
    assert waited == [10, 20]
