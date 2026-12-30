"""Tests for recording the stories with Gemini, and for cutting the noise at the end of a take."""

import base64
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
    BatchFailed,
    Encode,
    GeminiBatch,
    record_stories,
    samples,
    takes,
    to_mp3,
    to_opus,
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


@pytest.mark.parametrize("encode", [to_mp3, to_opus])
def test_a_recording_starts_and_ends_with_half_a_second_of_silence(encode: Encode) -> None:
    sound = heard(encode(tone()))
    loud = [i for i, x in enumerate(sound) if abs(x) > 1000]
    assert loud[0] / RATE == pytest.approx(0.5, abs=0.07)
    assert (len(sound) - loud[-1]) / RATE == pytest.approx(0.5, abs=0.07)


@pytest.mark.parametrize("encode", [to_mp3, to_opus])
def test_a_recording_fades_in_so_a_take_that_starts_loud_does_not_burst_in(encode: Encode) -> None:
    sound = heard(encode(tone()))
    start = next(i for i, x in enumerate(sound) if abs(x) > 100)
    assert max(abs(x) for x in sound[start : start + RATE // 200]) < 4000


def test_an_opus_is_much_smaller_than_its_mp3_and_sounds_the_same() -> None:
    mp3, opus = to_mp3(tone()), to_opus(tone())
    assert opus.startswith(b"OggS")
    assert len(opus) < len(mp3) / 2
    sound, original = heard(opus), heard(mp3)
    # The tone and the silences around it. An MP3 also pads itself, by up to a tenth of a second.
    assert len(sound) / RATE == pytest.approx(0.5 + 1 + 0.5, abs=0.01)
    assert max(sound) == pytest.approx(max(original), rel=0.15)


def test_an_opus_of_the_same_take_is_always_the_same_file() -> None:
    # It's named by its hash, so making it again mustn't give the app a new one to download.
    assert to_opus(tone()) == to_opus(tone())


RACHEL = {
    "id": 1570,
    "he_name": "רחל",
    "name": "Rachel",
    "text": "Rachel settled in Rehovot.",
    "opening": "Rachel Street is named for a poet.",
    "replaces": "",
}
SHABAZI = {
    "id": 1801,
    "he_name": "שבזי, שלום",
    "name": "Shalom Shabazi",
    "text": "He was born in Shabaz.",
    "opening": "Shabazi Street.",
    "replaces": "",
}
POINTED = {"Rachel": "רָחֵל", "Rehovot": None}
NOW = datetime(2026, 12, 12, 7, 41, 5, 123456, tzinfo=UTC)


class FakeVoice:
    """Says each batch of texts it's given, and keeps them."""

    def __init__(self) -> None:
        self.batches: list[list[str]] = []

    @property
    def said(self) -> list[str]:
        return [text for batch in self.batches for text in batch]

    def __call__(self, texts: list[str]) -> list[bytes | None]:
        self.batches.append(texts)
        return [(sound(2000, 50) + sound(12000, 10)).tobytes() for _ in texts]


def fake_mp3(samples: array) -> bytes:
    return samples.tobytes()


def fake_opus(samples: array) -> bytes:
    return b"opus" + samples.tobytes()


def no_problems(shown: str, spoken: str, mp3: bytes, seconds: float) -> list[dict]:
    return []


def record(
    tmp_path: Path,
    voice: FakeVoice,
    names: list[str],
    again: bool = False,
    batch_size: int = 10,
    check=no_problems,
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
        again,
        encode=fake_mp3,
        encode_opus=fake_opus,
        batch_size=batch_size,
        check=check,
        now=lambda: NOW,
    )


def test_records_the_spoken_text_and_lists_the_recording(tmp_path: Path) -> None:
    voice = FakeVoice()
    assert record(tmp_path, voice, ["Rachel"]) == ["1570"]

    assert voice.said == ["רָחֵל Street is named for a poet. רָחֵל settled in Rehovot."]
    mp3 = sound(2000, 49).tobytes()
    sha256 = hashlib.sha256(mp3).hexdigest()
    assert (tmp_path / "out" / f"{sha256}.mp3").read_bytes() == mp3
    listed = json.loads((tmp_path / "made.json").read_text())["recordings"]
    assert list(listed) == ["1570"]
    # Where it is follows from its hash, so the stories file adds the address when published.
    assert "url" not in listed["1570"]
    assert listed["1570"]["sha256"] == sha256
    # The app plays the Opus, made from the take like the MP3, which is kept as the original.
    opus = fake_opus(sound(2000, 49))
    opus_sha256 = hashlib.sha256(opus).hexdigest()
    assert (tmp_path / "out" / f"{opus_sha256}.ogg").read_bytes() == opus
    assert listed["1570"]["opus_sha256"] == opus_sha256
    assert listed["1570"]["seconds"] == pytest.approx(0.5 + 49 / 50 + 0.5)
    assert listed["1570"]["recording_hash"]
    assert listed["1570"]["recorded_at"] == "2026-12-12T07:41:05Z"


def test_finds_stories_by_hebrew_or_english_name(tmp_path: Path) -> None:
    assert record(tmp_path, FakeVoice(), ["שבזי, שלום", "Rachel"]) == ["1801", "1570"]


def test_finds_stories_by_id(tmp_path: Path) -> None:
    # Two stories can share a heading or an English name, but never an ID.
    assert record(tmp_path, FakeVoice(), ["1801"]) == ["1801"]


def test_fails_on_a_story_it_does_not_know(tmp_path: Path) -> None:
    with pytest.raises(ValueError, match="Rahel"):
        record(tmp_path, FakeVoice(), ["Rahel"])


def test_does_not_record_an_unchanged_story_again(tmp_path: Path) -> None:
    record(tmp_path, FakeVoice(), ["Rachel"])
    voice = FakeVoice()
    assert record(tmp_path, voice, ["Rachel", "Shalom Shabazi"]) == ["1801"]
    assert voice.said == ["Shabazi Street. He was born in Shabaz."]
    assert list(json.loads((tmp_path / "made.json").read_text())["recordings"]) == [
        "1570",
        "1801",
    ]


def test_records_a_story_again_when_its_text_changes(tmp_path: Path) -> None:
    record(tmp_path, FakeVoice(), ["Rachel"])
    (tmp_path / "pointed.json").write_text(json.dumps({"Rachel": "רָחֵל", "Rehovot": "רְחוֹבוֹת"}))
    assert record(tmp_path, FakeVoice(), ["Rachel"]) == ["1570"]


def test_records_a_story_again_when_asked(tmp_path: Path) -> None:
    record(tmp_path, FakeVoice(), ["Rachel"])
    assert record(tmp_path, FakeVoice(), ["Rachel"], again=True) == ["1570"]


def test_records_the_stories_in_batches(tmp_path: Path) -> None:
    voice = FakeVoice()
    names = ["Rachel", "Shalom Shabazi"]
    assert sorted(record(tmp_path, voice, names, batch_size=1)) == ["1570", "1801"]
    assert len(voice.batches) == 2
    listed = json.loads((tmp_path / "made.json").read_text())["recordings"]
    assert list(listed) == ["1570", "1801"]


class OneFailsVoice(FakeVoice):
    """A voice that gives no take for the first text of each batch."""

    def __call__(self, texts: list[str]) -> list[bytes | None]:
        return [None] + super().__call__(texts)[1:]


def test_lists_only_the_stories_that_got_a_take(tmp_path: Path) -> None:
    assert record(tmp_path, OneFailsVoice(), ["Rachel", "Shalom Shabazi"]) == ["1801"]
    assert list(json.loads((tmp_path / "made.json").read_text())["recordings"]) == ["1801"]


class FlagsRachel:
    """A check that hears "Rahel" in the first so many takes of Rachel's story."""

    def __init__(self, times: int) -> None:
        self.times = times
        self.heard: list[tuple[str, str, float]] = []

    def __call__(self, shown: str, spoken: str, mp3: bytes, seconds: float) -> list[dict]:
        self.heard.append((shown, spoken, seconds))
        if shown.startswith("Rachel") and self.times:
            self.times -= 1
            return [{"written": "Rachel", "heard": "Rahel"}]
        return []


def test_checks_each_take_against_the_text_shown_and_recorded(tmp_path: Path) -> None:
    check = FlagsRachel(0)
    record(tmp_path, FakeVoice(), ["Rachel"], check=check)
    assert check.heard == [
        (
            "Rachel Street is named for a poet. Rachel settled in Rehovot.",
            "רָחֵל Street is named for a poet. רָחֵל settled in Rehovot.",
            pytest.approx(49 / 50),
        )
    ]


def test_takes_a_flagged_story_again(tmp_path: Path) -> None:
    voice = FakeVoice()
    assert record(tmp_path, voice, ["Rachel", "Shalom Shabazi"], check=FlagsRachel(1)) == [
        "1801",
        "1570",
    ]
    assert voice.batches == [
        [
            "רָחֵל Street is named for a poet. רָחֵל settled in Rehovot.",
            "Shabazi Street. He was born in Shabaz.",
        ],
        ["רָחֵל Street is named for a poet. רָחֵל settled in Rehovot."],
    ]
    assert "problems" not in json.loads((tmp_path / "made.json").read_text())["recordings"]["1570"]


def test_keeps_the_problems_of_a_story_still_flagged_after_four_more_takes(tmp_path: Path) -> None:
    voice = FakeVoice()
    assert record(tmp_path, voice, ["Rachel"], check=FlagsRachel(6)) == ["1570"]
    assert len(voice.said) == 5
    listed = json.loads((tmp_path / "made.json").read_text())["recordings"]
    assert listed["1570"]["problems"] == [{"written": "Rachel", "heard": "Rahel"}]


def test_says_each_story_as_it_is_recorded(
    tmp_path: Path, capsys: pytest.CaptureFixture[str]
) -> None:
    record(tmp_path, FakeVoice(), ["Rachel", "Shalom Shabazi"])
    assert capsys.readouterr().out.splitlines() == ["Recorded רחל", "Recorded שבזי, שלום"]


def inlined(*responses: dict) -> dict:
    return {"response": {"inlinedResponses": {"inlinedResponses": list(responses)}}}


def take(key: str, audio: bytes) -> dict:
    data = base64.b64encode(audio).decode()
    part = {"inlineData": {"mimeType": "audio/wav", "data": data}}
    return {"metadata": {"key": key}, "response": {"candidates": [{"content": {"parts": [part]}}]}}


def test_reads_the_takes_of_a_batch_in_the_order_they_were_asked_for() -> None:
    batch = inlined(take("1", b"second"), take("0", b"first"))
    assert takes(batch, 2) == [b"first", b"second"]


def test_gives_no_take_for_a_request_that_failed(capsys: pytest.CaptureFixture[str]) -> None:
    failed = {"metadata": {"key": "0"}, "error": {"code": 500, "message": "Internal error"}}
    assert takes(inlined(failed, take("1", b"second")), 2) == [None, b"second"]
    assert "Internal error" in capsys.readouterr().out


def test_fails_when_the_batch_does_not_succeed() -> None:
    batch = {"metadata": {"state": "BATCH_STATE_EXPIRED"}}
    with pytest.raises(BatchFailed, match="EXPIRED"):
        takes(batch, 1)


def test_says_how_a_batch_is_getting_on_while_it_waits(
    monkeypatch: pytest.MonkeyPatch, capsys: pytest.CaptureFixture[str]
) -> None:
    def state(name: str, pending: int) -> dict:
        stats = {"requestCount": "2", "pendingRequestCount": str(pending)}
        return {"name": "batches/1", "metadata": {"state": name, "batchStats": stats}}

    answers = iter(
        [state("BATCH_STATE_PENDING", 2)]
        + [state("BATCH_STATE_RUNNING", 1)] * 10
        + [{**inlined(take("0", b"a"), take("1", b"b")), "name": "batches/1", "done": True}]
    )
    monkeypatch.setattr(
        "derech_agav_pipeline.recordings.record._call", lambda path, body=None: next(answers)
    )
    assert GeminiBatch(sleep=lambda seconds: None)(["first", "second"]) == [b"a", b"b"]
    out = capsys.readouterr().out
    assert "Sent 2 stories to Gemini as batches/1" in out
    assert "Still waiting for batches/1 after 5 minutes: running, 1 of 2 done" in out


class BatchesAtOnceVoice(FakeVoice):
    """A voice that only answers once two batches are waiting on it at the same time."""

    def __init__(self) -> None:
        super().__init__()
        self.both_sent = threading.Barrier(2, timeout=5)

    def __call__(self, texts: list[str]) -> list[bytes | None]:
        self.both_sent.wait()
        return super().__call__(texts)


def test_sends_all_the_batches_before_waiting_for_any(tmp_path: Path) -> None:
    voice = BatchesAtOnceVoice()
    recorded = record(tmp_path, voice, ["Rachel", "Shalom Shabazi"], batch_size=1)
    assert sorted(recorded) == sorted(["1570", "1801"])
    listed = json.loads((tmp_path / "made.json").read_text())["recordings"]
    assert list(listed) == ["1570", "1801"]
