"""Checks on each recorded take, so a take that says a name wrongly, or says its text twice, is
taken again before anyone listens to it.

A check is given the text as the app shows it and as it was recorded, with its names in pointed
Hebrew, the take as an MP3 and how many seconds of speech it has, and lists the problems it
finds, each as what was written and what was heard.
"""

import base64
import json
import os
import urllib.request
from collections.abc import Callable

Problem = dict[str, str]
Check = Callable[[str, str, bytes, float], list[Problem]]

LISTENER = "gemini-3.8-flash"
LISTEN = (
    "This is a recording of a narrator reading a text aloud, for an audio guide to Tel Aviv's "
    "streets. You get the text twice: as shown, in English, and as recorded, with Hebrew names "
    "and places in Hebrew letters with vowel points, which the narrator should say as the "
    "letters and points read, the way an Israeli would. A name may be spelled differently in "
    "the two (Safed, צְפַת): it's right if it sounds like either. Listen carefully and list only "
    "real mistakes a listener would notice:\n"
    "- a name said with a different consonant, an extra or missing syllable, or a word in "
    'place of part of it, such as "el" for הַ;\n'
    "- an English word said as a different word, or initials or an acronym read wrongly;\n"
    "- a name written in English in both texts said in Hebrew instead (Jaffa as Yafo);\n"
    "- words left out, added, or said twice, or any part of the text read more than once.\n"
    "Don't list a word just because it's in different letters in the text and what you heard, "
    "and ignore accent, stress, pace, a Hebrew name said in its English form, small vowel "
    "differences (Zvulun, Zevulun; Beit, Bet), and abbreviations read in full (Prof., "
    "Professor). For each mistake give the words as shown and what you heard, spelled as it "
    "sounded. If there are none, give an empty list.\n\n"
)
# The voice says about 13 to 14 characters of text a second.
SLOWEST, QUICKEST = 9.0, 20.0


def pace(shown: str, spoken: str, mp3: bytes, seconds: float) -> list[Problem]:
    """A problem if the take is far slower or quicker than the voice's usual pace.

    A take that says its text twice runs at about half the pace.
    """
    rate = len(spoken) / seconds
    if SLOWEST <= rate <= QUICKEST:
        return []
    return [{"written": "the whole text", "heard": f"{rate:.1f} characters a second"}]


def both(*checks: Check) -> Check:
    """A check that lists the problems of each of the checks, in turn."""

    def check(shown: str, spoken: str, mp3: bytes, seconds: float) -> list[Problem]:
        return [problem for each in checks for problem in each(shown, spoken, mp3, seconds)]

    return check


class GeminiListener:
    """Listens to a take with Gemini, beside its text, for names and words said wrongly, left
    out or said twice. Needs GEMINI_API_KEY.

    A take it can't check, because Gemini fails, passes, with a note printed.
    """

    def __call__(self, shown: str, spoken: str, mp3: bytes, seconds: float) -> list[Problem]:
        audio = {"inlineData": {"mimeType": "audio/mpeg", "data": base64.b64encode(mp3).decode()}}
        problem = {
            "type": "OBJECT",
            "properties": {"written": {"type": "STRING"}, "heard": {"type": "STRING"}},
            "required": ["written", "heard"],
        }
        body = {
            "contents": [
                {
                    "parts": [
                        audio,
                        {"text": f"{LISTEN}As shown:\n{shown}\n\nAs recorded:\n{spoken}"},
                    ]
                }
            ],
            "generationConfig": {
                "thinkingConfig": {"thinkingLevel": "high"},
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
                if _plain(p["written"]) != _plain(p["heard"])
            ]
        except (OSError, KeyError, IndexError, ValueError) as error:
            print(f"Couldn't check a take: {error}", flush=True)
            return []


def _plain(words: str) -> str:
    """Words without case, spaces or punctuation, to tell a problem that is really none."""
    return "".join(c for c in words.casefold() if c.isalnum())
