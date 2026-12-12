"""Checks on each recorded take, so a take that says a name wrongly, or says its text twice, is
taken again before anyone listens to it.

A check is given the text the app shows, the take as an MP3 and how many seconds of speech it
has, and lists the problems it finds, each as what was written and what was heard.
"""

import base64
import json
import os
import urllib.request
from collections.abc import Callable

Problem = dict[str, str]
Check = Callable[[str, bytes, float], list[Problem]]

LISTENER = "gemini-3.8-flash"
LISTEN = (
    "This is a recording of a narrator reading the text below aloud, for an audio guide to Tel "
    "Aviv's streets. Hebrew names in the text are written in English letters, as they're "
    "usually spelled; the narrator should say them as an Israeli would. Listen carefully and "
    "list every problem a listener would notice:\n"
    "- a name or word said differently from how its spelling reads, such as a different "
    'consonant, an extra or missing syllable, or "el" said for "Ha";\n'
    "- words left out, added, or said twice, or any part of the text read more than once;\n"
    "- anything else that isn't the text.\n"
    "Ignore accent, small vowel differences that are normal for the name, pace and stress. For "
    "each problem give the words as written and what you heard, spelled as it sounded. If there "
    "are no problems, give an empty list.\n\nThe text:\n"
)
# The voice says about 13 to 14 characters of text a second.
SLOWEST, QUICKEST = 9.0, 20.0


def pace(text: str, mp3: bytes, seconds: float) -> list[Problem]:
    """A problem if the take is far slower or quicker than the voice's usual pace.

    A take that says its text twice runs at about half the pace.
    """
    rate = len(text) / seconds
    if SLOWEST <= rate <= QUICKEST:
        return []
    return [{"written": "the whole text", "heard": f"{rate:.1f} characters a second"}]


def both(*checks: Check) -> Check:
    """A check that lists the problems of each of the checks, in turn."""

    def check(text: str, mp3: bytes, seconds: float) -> list[Problem]:
        return [problem for each in checks for problem in each(text, mp3, seconds)]

    return check


class GeminiListener:
    """Listens to a take with Gemini, beside its text, for names and words said wrongly, left
    out or said twice. Needs GEMINI_API_KEY.

    A take it can't check, because Gemini fails, passes, with a note printed.
    """

    def __call__(self, text: str, mp3: bytes, seconds: float) -> list[Problem]:
        audio = {"inlineData": {"mimeType": "audio/mpeg", "data": base64.b64encode(mp3).decode()}}
        problem = {
            "type": "OBJECT",
            "properties": {"written": {"type": "STRING"}, "heard": {"type": "STRING"}},
            "required": ["written", "heard"],
        }
        body = {
            "contents": [{"parts": [audio, {"text": LISTEN + text}]}],
            "generationConfig": {
                "thinkingConfig": {"thinkingLevel": "low"},
                "responseMimeType": "application/json",
                "responseSchema": {
                    "type": "OBJECT",
                    "properties": {"problems": {"type": "ARRAY", "items": problem}},
                    "required": ["problems"],
                },
            },
        }
        request = urllib.request.Request(
            f"https://generativelanguage.googleapis.com/v1beta/models/{LISTENER}:generateContent",
            json.dumps(body).encode(),
            {"Content-Type": "application/json", "x-goog-api-key": os.environ["GEMINI_API_KEY"]},
        )
        try:
            with urllib.request.urlopen(request, timeout=300) as response:
                reply = json.load(response)
            answer = reply["candidates"][0]["content"]["parts"][0]["text"]
            return [
                {"written": p["written"], "heard": p["heard"]}
                for p in json.loads(answer)["problems"]
            ]
        except (OSError, KeyError, IndexError, ValueError) as error:
            print(f"Couldn't check a take: {error}", flush=True)
            return []
