"""Command-line entry point for recording the stories, which ./go runs."""

import argparse
import os
from pathlib import Path

from .record import GeminiVoice, patiently, record_stories


def record_main() -> None:
    parser = argparse.ArgumentParser(
        description="Record the named stories with Gemini's text to speech, skipping any already "
        "recorded from the same text, voice and style."
    )
    parser.add_argument("en", type=Path, help="the translated street guide")
    parser.add_argument("pointed", type=Path, help="the list of pointed Hebrew names")
    parser.add_argument("recordings", type=Path, help="JSON file of recordings to update")
    parser.add_argument("out", type=Path, help="folder to write the new MP3s to, for uploading")
    parser.add_argument("names", nargs="+", help="the stories, by English or Hebrew name")
    parser.add_argument("--again", action="store_true", help="record them again, for a new take")
    parser.add_argument(
        "--workers", type=int, default=4, help="how many stories to record at once (default 4)"
    )
    args = parser.parse_args()
    public_url = os.environ["R2_PUBLIC_URL"]
    recorded = record_stories(
        args.en,
        args.pointed,
        args.recordings,
        args.out,
        patiently(GeminiVoice()),
        args.names,
        public_url,
        args.again,
        workers=args.workers,
    )
    print(f"Recorded {len(recorded)} of {len(args.names)} stories")
