"""Tests for when each published story was last changed, for the review site."""

from derech_agav_pipeline.stories.edited import edited_dates

NOW = "2026-12-21T08:00:00Z"


def story(id: int, text: str = "Poet.", recording: str = "r1", image: str | None = None) -> dict:
    return {
        "id": id,
        "name": f"Story {id}",
        "text": text,
        "recording": {"sha256": recording, "seconds": 4},
        **({"image": {"key": image, "credit": {"author": "A"}}} if image else {}),
        "streets": [id * 10],
    }


def stories(*items: dict) -> dict:
    return {"format": 5, "stories": list(items)}


RECORDINGS = {
    "recordings": {
        "1": {"sha256": "r1", "recorded_at": "2026-12-10T09:00:00Z"},
        "2": {"sha256": "r1"},
    }
}

IMAGES = {"images": {"1": {"sha256": "p1", "small_sha256": "q1"}}}


def test_with_nothing_published_before_a_story_was_last_changed_when_it_was_recorded() -> None:
    dates = edited_dates(stories(story(1), story(2)), RECORDINGS, IMAGES, None, None, NOW)

    assert dates == {"1": "2026-12-10T09:00:00Z"}


def test_a_story_that_has_not_changed_keeps_its_date() -> None:
    before = stories(story(1, image="p1"))
    dates = edited_dates(
        stories(story(1, image="p1")),
        RECORDINGS,
        IMAGES,
        before,
        {"1": "2026-12-01T00:00:00Z"},
        NOW,
    )

    assert dates == {"1": "2026-12-01T00:00:00Z"}


def test_a_new_text_recording_or_image_changes_the_date_to_now() -> None:
    before = stories(story(1), story(2), story(3))
    after = stories(
        story(1, text="Poet and writer."), story(2, recording="r2"), story(3, image="p1")
    )
    old = {"1": "2026-12-01T00:00:00Z", "2": "2026-12-01T00:00:00Z", "3": "2026-12-01T00:00:00Z"}

    assert edited_dates(after, RECORDINGS, IMAGES, before, old, NOW) == {
        "1": NOW,
        "2": NOW,
        "3": NOW,
    }


def test_the_same_take_in_another_file_format_does_not_change_the_date() -> None:
    before, after = stories(story(1, recording="r1")), stories(story(1, recording="o1"))
    after["stories"][0]["recording"]["extension"] = "ogg"
    old = {"1": "2026-12-01T00:00:00Z"}

    assert edited_dates(after, RECORDINGS, IMAGES, before, old, NOW) == old


def test_the_same_image_in_a_smaller_file_or_back_in_its_original_does_not_change_the_date() -> (
    None
):
    original, small = stories(story(1, image="p1")), stories(story(1, image="q1"))
    old = {"1": "2026-12-01T00:00:00Z"}

    assert edited_dates(small, RECORDINGS, IMAGES, original, old, NOW) == old
    assert edited_dates(original, RECORDINGS, IMAGES, small, old, NOW) == old


def test_a_story_published_for_the_first_time_was_changed_now() -> None:
    assert edited_dates(
        stories(story(1), story(4)), RECORDINGS, IMAGES, stories(story(1)), {}, NOW
    ) == {
        "1": "2026-12-10T09:00:00Z",
        "4": NOW,
    }


def test_stories_no_longer_published_are_left_out() -> None:
    before = stories(story(1), story(2))
    old = {"1": "2026-12-01T00:00:00Z", "2": "2026-12-02T00:00:00Z"}

    assert edited_dates(stories(story(1)), RECORDINGS, IMAGES, before, old, NOW) == {
        "1": "2026-12-01T00:00:00Z"
    }
