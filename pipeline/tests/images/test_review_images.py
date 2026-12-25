"""Tests for the page that shows a branch's new and changed pictures."""

from derech_agav_pipeline.images.review import review_page

STORIES = [
    {"id": 1, "name": "Av"},
    {"id": 70, "name": "Alexander Jannaeus"},
    {"id": 240, "name": "Bialik & Sons"},
]


def image(sha256: str, **caption: str) -> dict:
    credit = {"author": "Artist's impression", "licence": "made with Gemini"}
    return {"sha256": sha256, **credit, **caption}


def test_shows_only_the_pictures_that_are_new_or_changed() -> None:
    before = {"1": image("a1"), "70": image("j1")}
    now = {"1": image("a1"), "70": image("j2"), "240": image("b1")}

    page = review_page(STORIES, now, before)

    assert "a1.webp" not in page
    assert "/app/images/j2.webp" in page
    assert "/app/images/b1.webp" in page
    assert "1 new, 1 replaced" in page


def test_shows_the_picture_it_replaces() -> None:
    page = review_page(STORIES, {"70": image("j2")}, {"70": image("j1")})

    assert "/app/images/j1.webp" in page


def test_shows_a_picture_whose_caption_or_credit_changed() -> None:
    page = review_page(STORIES, {"70": image("j1", caption="Pelted")}, {"70": image("j1")})

    assert "/app/images/j1.webp" in page
    assert "Pelted" in page
    assert "1 with new words" in page


def test_gives_each_picture_its_story_and_what_the_app_says_under_it() -> None:
    page = review_page(
        STORIES, {"70": image("j", caption="Hit by <etrogs>"), "240": image("b")}, {}
    )

    assert "Alexander Jannaeus" in page
    assert "Hit by &lt;etrogs&gt;" in page
    # With no caption, the app shows the credit.
    assert "Bialik &amp; Sons" in page
    assert "Artist&#x27;s impression, made with Gemini" in page


def test_says_so_when_no_picture_changed() -> None:
    assert "No pictures changed" in review_page(STORIES, {"1": image("a1")}, {"1": image("a1")})
