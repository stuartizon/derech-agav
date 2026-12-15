"""Pick the Wikidata entry each story is about, with Claude, through its Batch API."""

import json
import sys
import time
from typing import Any

# Haiku answers first, cheaply; Opus answers only for the stories Haiku is unsure of.
MODELS = ("claude-haiku-5-5", "claude-opus-5-5")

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
- When in doubt, give null: a missing picture is better than a wrong one.

Also say whether you're sure. Say you're unsure if the story could be about more than one of \
the entries, if the entry's facts don't clearly match the story's, or if you'd want to read \
more before deciding."""

type Request = dict[str, Any]


# The same answer shape for every story: the API compiles each new shape before using it, and
# only so many a minute, so a shape per story makes most of a batch fail. Whether the ID is one
# of the story's candidates is checked once the answer is back.
SCHEMA = {
    "type": "object",
    "properties": {
        "wikidata": {"anyOf": [{"type": "string"}, {"type": "null"}]},
        "sure": {"type": "boolean"},
    },
    "required": ["wikidata", "sure"],
    "additionalProperties": False,
}


def params(request: Request, model: str) -> dict:
    """The Messages API request that asks Claude's [model] which entry a story is about."""
    story, candidates = request["story"], request["candidates"]
    content = {
        "story": {"name": story["name"], "text": story["text"]},
        "wikidata_entries": candidates,
    }
    return {
        "model": model,
        "max_tokens": 4000,
        "system": PROMPT,
        "messages": [{"role": "user", "content": json.dumps(content, ensure_ascii=False)}],
        "output_config": {
            "effort": "low",
            "format": {"type": "json_schema", "schema": SCHEMA},
        },
    }


class ClaudePicker:
    """
    Asks Claude about every story, in batches, at half the price of asking about each: Haiku
    about all of them, then Opus about those Haiku is unsure of or couldn't answer.
    """

    def __init__(self, client: Any = None, poll_seconds: int = 30) -> None:
        if client is None:
            import anthropic

            # Reads ANTHROPIC_API_KEY, or the login from `ant auth login`.
            client = anthropic.Anthropic()
        self._client = client
        self._poll_seconds = poll_seconds

    def __call__(self, requests: dict[str, Request]) -> dict[str, str | None]:
        picks: dict[str, str | None] = {}
        left = requests
        for n, model in enumerate(MODELS):
            last = n == len(MODELS) - 1
            answers = self._ask(model, left)
            for key, answer in answers.items():
                if answer["sure"] or last:
                    picks[key] = answer["wikidata"]
            # Stories left out of picks after the last model are asked again on the next run.
            left = {key: request for key, request in left.items() if key not in picks}
        return picks

    def _ask(self, model: str, requests: dict[str, Request]) -> dict[str, dict]:
        """[model]'s answers about these stories, leaving out those it couldn't answer."""
        if not requests:
            return {}
        # A batch request's ID can only be ASCII, so each story goes by its place in the list.
        keys = list(requests)
        batch = self._client.messages.batches.create(
            requests=[
                {"custom_id": f"story-{n}", "params": params(requests[key], model)}
                for n, key in enumerate(keys)
            ]
        )
        print(f"Asking {model} about {len(keys)} stories in batch {batch.id}", flush=True)
        while batch.processing_status != "ended":
            time.sleep(self._poll_seconds)
            batch = self._client.messages.batches.retrieve(batch.id)
        answers: dict[str, dict] = {}
        for result in self._client.messages.batches.results(batch.id):
            key = keys[int(result.custom_id.removeprefix("story-"))]
            message = result.result.message if result.result.type == "succeeded" else None
            if message is None or message.stop_reason != "end_turn":
                why = (
                    getattr(getattr(result.result, "error", None), "error", None)
                    or result.result.type
                )
                print(f"{model} couldn't answer about {key}: {why}", file=sys.stderr)
                continue
            text = next(block.text for block in message.content if block.type == "text")
            answer = json.loads(text)
            ids = {candidate["id"] for candidate in requests[key]["candidates"]}
            if answer["wikidata"] is not None and answer["wikidata"] not in ids:
                # Not one of the entries it was given, so never picked.
                answer = {"wikidata": None, "sure": False}
            answers[key] = answer
        unsure = sum(not answer["sure"] for answer in answers.values())
        print(f"{model} answered about {len(answers)}, unsure of {unsure}", flush=True)
        return answers
