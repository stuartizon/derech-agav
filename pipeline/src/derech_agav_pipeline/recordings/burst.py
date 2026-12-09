"""Cutting the burst of noise that Gemini's text to speech leaves at the end of every take.

The burst is a fifth of a second or so of loud noise, sometimes after a pause and sometimes
straight after the last word. It's much louder than speech, so it's found by loudness.
"""

import math
from array import array

RATE = 24000  # Gemini's samples a second
_WINDOW = RATE // 50  # 20 ms
_SILENT = 50  # loudness below which a window is silence
_LOUD = 6000  # loudness above which a window is the burst, not speech
_LONGEST = 25  # windows: the burst is at most half a second
_SHORTEST = 3  # windows: a loud stretch shorter than 60 ms is speech


def cut_burst(samples: array) -> array:
    """The take without the burst at its end, if it has one, and without silence after it.

    The burst is the last stretch, up to half a second, that starts loud and is mostly loud: it
    can dip for a window or two. One window before it goes too, so no click of it is left.
    """
    levels = [_loudness(samples[i : i + _WINDOW]) for i in range(0, len(samples), _WINDOW)]
    end = _last_sound(levels)
    start = end
    for i in range(end - 1, max(0, end - _LONGEST) - 1, -1):
        stretch = levels[i:end]
        if levels[i] > _LOUD and sum(v > _LOUD for v in stretch) >= 0.6 * len(stretch):
            start = i
    if sum(v > _LOUD for v in levels[start:end]) >= _SHORTEST:
        end = _last_sound(levels[: max(0, start - 1)])
    return samples[: end * _WINDOW]


def _loudness(window: array) -> float:
    return math.sqrt(sum(x * x for x in window) / len(window))


def _last_sound(levels: list[float]) -> int:
    """How many windows there are up to the end of the last one that isn't silence."""
    return next((i + 1 for i in range(len(levels) - 1, -1, -1) if levels[i] > _SILENT), 0)
