"""Tests for asking Claude which Wikidata entry each story is about."""

import json
from types import SimpleNamespace

from derech_agav_pipeline.pictures.pick import ClaudePicker


class FakeBatches:
    """Claude's Batch API, answering each request with the answers given for its model."""

    def __init__(self, answers: dict[str, dict[str, dict | None]]) -> None:
        self._answers = answers
        self.models: list[list[str]] = []
        self.requests: list[dict] = []
        self._batches: dict[str, list[dict]] = {}

    def create(self, requests: list[dict]) -> SimpleNamespace:
        batch_id = f"batch-{len(self._batches)}"
        self._batches[batch_id] = requests
        self.requests += requests
        self.models.append([request["params"]["model"] for request in requests])
        return SimpleNamespace(id=batch_id, processing_status="ended")

    def retrieve(self, batch_id: str) -> SimpleNamespace:
        return SimpleNamespace(id=batch_id, processing_status="ended")

    def results(self, batch_id: str) -> list[SimpleNamespace]:
        results = []
        for request in self._batches[batch_id]:
            params = request["params"]
            name = json.loads(params["messages"][0]["content"])["story"]["name"]
            answer = self._answers[params["model"]][name]
            if answer is None:
                result = SimpleNamespace(type="errored")
            else:
                message = SimpleNamespace(
                    stop_reason="end_turn",
                    content=[SimpleNamespace(type="text", text=json.dumps(answer))],
                )
                result = SimpleNamespace(type="succeeded", message=message)
            results.append(SimpleNamespace(custom_id=request["custom_id"], result=result))
        return results


def ask(name: str) -> dict:
    return {
        "story": {"name": name, "text": "A story."},
        "candidates": [{"id": "Q1", "label": name}, {"id": "Q2", "label": name}],
    }


def picker(answers: dict[str, dict[str, dict | None]]) -> tuple[ClaudePicker, FakeBatches]:
    batches = FakeBatches(answers)
    return ClaudePicker(SimpleNamespace(messages=SimpleNamespace(batches=batches)), 0), batches


def test_asks_haiku_first_and_opus_only_about_the_stories_haiku_is_unsure_of() -> None:
    pick, batches = picker(
        {
            "claude-haiku-5-5": {
                "Bialik": {"wikidata": "Q1", "sure": True},
                "Avimelech": {"wikidata": "Q1", "sure": False},
            },
            "claude-opus-5-5": {"Avimelech": {"wikidata": "Q2", "sure": True}},
        }
    )

    picks = pick({"bialik": ask("Bialik"), "avimelech": ask("Avimelech")})

    assert picks == {"bialik": "Q1", "avimelech": "Q2"}
    assert batches.models == [["claude-haiku-5-5"] * 2, ["claude-opus-5-5"]]


def test_takes_opus_at_its_word_even_when_it_is_unsure() -> None:
    pick, _ = picker(
        {
            "claude-haiku-5-5": {"Av": {"wikidata": "Q1", "sure": False}},
            "claude-opus-5-5": {"Av": {"wikidata": None, "sure": False}},
        }
    )

    assert pick({"av": ask("Av")}) == {"av": None}


def test_asks_opus_about_stories_haiku_could_not_answer() -> None:
    pick, _ = picker(
        {
            "claude-haiku-5-5": {"Herzl": None},
            "claude-opus-5-5": {"Herzl": {"wikidata": "Q2", "sure": True}},
        }
    )

    assert pick({"herzl": ask("Herzl")}) == {"herzl": "Q2"}


def test_leaves_out_stories_neither_could_answer_so_the_next_run_asks_again() -> None:
    pick, _ = picker({"claude-haiku-5-5": {"Herzl": None}, "claude-opus-5-5": {"Herzl": None}})

    assert pick({"herzl": ask("Herzl")}) == {}


def test_asks_nothing_when_there_is_nothing_to_ask() -> None:
    pick, batches = picker({})

    assert pick({}) == {}
    assert batches.models == []


def test_asks_every_story_with_the_same_answer_shape_so_it_is_compiled_once() -> None:
    pick, batches = picker(
        {
            "claude-haiku-5-5": {
                "Bialik": {"wikidata": "Q1", "sure": True},
                "Herzl": {"wikidata": "Q2", "sure": True},
            }
        }
    )
    pick(
        {
            "bialik": ask("Bialik"),
            "herzl": {**ask("Herzl"), "candidates": [{"id": "Q2", "label": "Herzl"}]},
        }
    )

    formats = [
        json.dumps(request["params"]["output_config"]["format"], sort_keys=True)
        for request in batches.requests
    ]
    assert len(set(formats)) == 1


def test_treats_an_entry_that_was_not_a_candidate_as_unsure_and_never_picks_it() -> None:
    pick, batches = picker(
        {
            "claude-haiku-5-5": {"Bialik": {"wikidata": "Q9", "sure": True}},
            "claude-opus-5-5": {"Bialik": {"wikidata": "Q9", "sure": True}},
        }
    )

    assert pick({"bialik": ask("Bialik")}) == {"bialik": None}
    assert batches.models == [["claude-haiku-5-5"], ["claude-opus-5-5"]]
