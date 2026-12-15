"""Pick the Wikidata entry each story is about, with Claude, through its Batch API."""

import json
import sys
import time
from typing import Any

MODEL = "claude-opus-5-5"

PROMPT = """\
A walking app tells the stories behind Tel Aviv's street names. Each story says who or what a \
street is named after. To show a picture with it, the app needs the Wikidata entry the story \
is about.

You get a story, its name and English text, and the Wikidata entries a search for its name \
found. Give the ID of the entry the story is about, or null if none of them is.

- A person: the entry must be that person. Check that the dates, places and facts fit the \
story; people often share a name. Never pick another person, even a relative or namesake.
- A group, such as a family, a couple or a military unit: the entry for that group, not one \
of its members.
- A place: that place. For a place from ancient times, the ancient place or its remains, not \
a modern town with the same name.
- A plant or animal: the entry the story describes, by its common name, or its species or \
genus if the story names one.
- An idea, an event, a date or a word: the entry for it, if there is one.
- A building, institution or organization: that one.
- When in doubt, give null: a missing picture is better than a wrong one."""

type Request = dict[str, Any]


def schema(ids: list[str]) -> dict:
    """An answer that can only be one of these IDs, or null."""
    return {
        "type": "object",
        "properties": {
            "wikidata": {"anyOf": [{"type": "string", "enum": ids}, {"type": "null"}]},
        },
        "required": ["wikidata"],
        "additionalProperties": False,
    }


def params(request: Request) -> dict:
    """The Messages API request that asks Claude which entry a story is about."""
    story, candidates = request["story"], request["candidates"]
    content = {
        "story": {"name": story["name"], "text": story["text"]},
        "wikidata_entries": candidates,
    }
    return {
        "model": MODEL,
        "max_tokens": 4000,
        "system": PROMPT,
        "messages": [{"role": "user", "content": json.dumps(content, ensure_ascii=False)}],
        "output_config": {
            "effort": "low",
            "format": {"type": "json_schema", "schema": schema([c["id"] for c in candidates])},
        },
    }


class ClaudePicker:
    """Asks Claude about every story at once, in one batch, at half the price of asking each."""

    def __init__(self, client: Any = None, poll_seconds: int = 30) -> None:
        if client is None:
            import anthropic

            # Reads ANTHROPIC_API_KEY, or the login from `ant auth login`.
            client = anthropic.Anthropic()
        self._client = client
        self._poll_seconds = poll_seconds

    def __call__(self, requests: dict[str, Request]) -> dict[str, str | None]:
        if not requests:
            return {}
        # A batch request's ID can only be ASCII, so each story goes by its place in the list.
        keys = list(requests)
        batch = self._client.messages.batches.create(
            requests=[
                {"custom_id": f"story-{n}", "params": params(requests[key])}
                for n, key in enumerate(keys)
            ]
        )
        print(f"Asking Claude about {len(keys)} stories in batch {batch.id}", flush=True)
        while batch.processing_status != "ended":
            time.sleep(self._poll_seconds)
            batch = self._client.messages.batches.retrieve(batch.id)
        picks: dict[str, str | None] = {}
        for result in self._client.messages.batches.results(batch.id):
            key = keys[int(result.custom_id.removeprefix("story-"))]
            message = result.result.message if result.result.type == "succeeded" else None
            if message is None or message.stop_reason != "end_turn":
                # Left out, so the next run asks again.
                print(f"Claude couldn't answer about {key}: {result.result.type}", file=sys.stderr)
                continue
            text = next(block.text for block in message.content if block.type == "text")
            picks[key] = json.loads(text)["wikidata"]
        return picks
