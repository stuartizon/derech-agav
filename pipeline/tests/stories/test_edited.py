"""Tests for when each published story was last changed, for the review site."""

from derech_agav_pipeline.stories.edited import edited_dates

NOW = "2026-12-21T08:00:00Z"


def story(id: int, text: str = "Poet.", recording: str = "r1", picture: str | None = None) -> dict:
    return {
        "id": id,
        "name": f"Story {id}",
        "text": text,
        "recording": {"sha256": recording, "seconds": 4},
        **({"picture": {"key": picture, "credit": {"author": "A"}}} if picture else {}),
        "streets": [id * 10],
    }


def stories(*items: dict) -> dict:
    return {"format": 3, "stories": list(items)}


RECORDINGS = {
    "recordings": {
        "1": {"sha256": "r1", "recorded_at": "2026-12-10T09:00:00Z"},
        "2": {"sha256": "r1"},
    }
}


def test_with_nothing_published_before_a_story_was_last_changed_when_it_was_recorded() -> None:
    dates = edited_dates(stories(story(1), story(2)), RECORDINGS, None, None, NOW)

    assert dates == {"1": "2026-12-10T09:00:00Z"}


def test_a_story_that_has_not_changed_keeps_its_date() -> None:
    before = stories(story(1, picture="p1"))
    dates = edited_dates(
        stories(story(1, picture="p1")), RECORDINGS, before, {"1": "2026-12-01T00:00:00Z"}, NOW
    )

    assert dates == {"1": "2026-12-01T00:00:00Z"}


def test_a_new_text_recording_or_picture_changes_the_date_to_now() -> None:
    before = stories(story(1), story(2), story(3))
    after = stories(
        story(1, text="Poet and writer."), story(2, recording="r2"), story(3, picture="p1")
    )
    old = {"1": "2026-12-01T00:00:00Z", "2": "2026-12-01T00:00:00Z", "3": "2026-12-01T00:00:00Z"}

    assert edited_dates(after, RECORDINGS, before, old, NOW) == {"1": NOW, "2": NOW, "3": NOW}


def test_a_new_caption_changes_the_date_to_now() -> None:
    before = story(1, picture="p1")
    after = story(1, picture="p1")
    after["picture"]["caption"] = "At his desk"

    dates = edited_dates(stories(after), RECORDINGS, stories(before), {"1": "2026-12-01"}, NOW)

    assert dates == {"1": NOW}


def test_a_story_published_for_the_first_time_was_changed_now() -> None:
    assert edited_dates(stories(story(1), story(4)), RECORDINGS, stories(story(1)), {}, NOW) == {
        "1": "2026-12-10T09:00:00Z",
        "4": NOW,
    }


def test_stories_no_longer_published_are_left_out() -> None:
    before = stories(story(1), story(2))
    old = {"1": "2026-12-01T00:00:00Z", "2": "2026-12-02T00:00:00Z"}

    assert edited_dates(stories(story(1)), RECORDINGS, before, old, NOW) == {
        "1": "2026-12-01T00:00:00Z"
    }
