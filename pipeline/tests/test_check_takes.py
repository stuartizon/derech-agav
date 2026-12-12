"""Tests for the checks on each recorded take."""

from derech_agav_pipeline.recordings.check import both, pace

TEXT = "x" * 140  # about ten seconds of speech, at the voice's usual pace


def test_passes_a_take_at_the_usual_pace() -> None:
    assert pace(TEXT, TEXT, b"", 10.0) == []


def test_flags_a_take_far_slower_than_the_usual_pace() -> None:
    # A take that says its text twice runs at half the pace.
    assert pace(TEXT, TEXT, b"", 20.0) == [
        {"written": "the whole text", "heard": "7.0 characters a second"}
    ]


def test_flags_a_take_far_quicker_than_the_usual_pace() -> None:
    assert pace(TEXT, TEXT, b"", 5.0) == [
        {"written": "the whole text", "heard": "28.0 characters a second"}
    ]


def test_lists_the_problems_of_both_checks() -> None:
    def hears(shown: str, spoken: str, mp3: bytes, seconds: float) -> list[dict]:
        return [{"written": "Rachel", "heard": "Rahel"}]

    assert both(pace, hears)(TEXT, TEXT, b"", 20.0) == [
        {"written": "the whole text", "heard": "7.0 characters a second"},
        {"written": "Rachel", "heard": "Rahel"},
    ]
