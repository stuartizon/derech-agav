"""Tests for finding each story's picture on Wikidata and Wikimedia Commons."""

import io
import json
from pathlib import Path

from PIL import Image

from derech_agav_pipeline.pictures.crop import Box, square_around, square_picture
from derech_agav_pipeline.pictures.find import candidates, find_pictures, usable
from derech_agav_pipeline.pictures.review import review_page
from derech_agav_pipeline.pictures.wikimedia import WikimediaError


def entity(
    label: str,
    description: str = "",
    kinds: tuple[str, ...] = (),
    born: str | None = None,
    image: str | None = None,
) -> dict:
    claims: dict = {"P31": [{"mainsnak": {"datavalue": {"value": {"id": k}}}} for k in kinds]}
    if born:
        claims["P569"] = [{"mainsnak": {"datavalue": {"value": {"time": born}}}}]
    if image:
        claims["P18"] = [{"mainsnak": {"datavalue": {"value": image}}}]
    return {
        "labels": {"en": {"value": label}},
        "descriptions": {"en": {"value": description}},
        "claims": claims,
    }


def jpeg(width: int, height: int) -> bytes:
    out = io.BytesIO()
    Image.new("RGB", (width, height), "gray").save(out, "JPEG")
    return out.getvalue()


class FakeWikimedia:
    """Wikidata and Commons, answering from these dictionaries, and noting what was searched."""

    def __init__(self, found: dict[str, list[str]], entities: dict[str, dict], files: dict) -> None:
        self.found, self.entities_by_id, self.files = found, entities, files
        self.searched: list[tuple[str, str]] = []

    def search(self, text: str, language: str) -> list[str]:
        self.searched.append((text, language))
        if text == "Broken":
            raise WikimediaError("Wikidata said: internal_api_error")
        return self.found.get(text, [])

    def entities(self, ids: list[str]) -> dict[str, dict]:
        return {i: self.entities_by_id[i] for i in ids}

    def picture(self, file: str) -> dict:
        if file not in self.files:
            raise WikimediaError(f"No file {file} on Commons")
        return self.files[file]

    def download(self, url: str) -> bytes:
        # Darker to the right, so each part of it looks different.
        out = io.BytesIO()
        Image.linear_gradient("L").rotate(90).resize((300, 400)).save(out, "JPEG")
        return out.getvalue()


def commons_file(name: str, licence: str, author: str = "Avraham Soskin") -> dict:
    return {
        "url": f"https://upload.wikimedia.org/{name}",
        "page": f"https://commons.wikimedia.org/wiki/File:{name}",
        "licence": licence,
        "licence_url": "https://creativecommons.org/licenses/by-sa/3.0"
        if "CC" in licence
        else None,
        "author": author,
    }


BIALIK = {"he_name": "ביאליק, חיים נחמן", "name": "Hayim Nahman Bialik", "text": "Poet."}
AV = {"he_name": "אב", "name": "Av", "text": "The fifth month."}
ALFASI = {"he_name": "אלפסי, יצחק, הרב", "name": "Rabbi Isaac Alfasi", "text": "A sage."}
WIKIMEDIA = FakeWikimedia(
    found={
        "Hayim Nahman Bialik": ["Q359705", "Q1"],
        "חיים נחמן ביאליק": ["Q359705"],
        "Av": ["Q2"],
        "Isaac Alfasi": ["Q3"],
    },
    entities={
        "Q359705": entity(
            "Hayim Nahman Bialik", "Hebrew poet", ("Q5",), "+1873-01-09", "Bialik.jpg"
        ),
        "Q1": entity("Bialik", "family name", ("Q101352",)),
        "Q2": entity("Av", "Hebrew month", ("Q6",)),
        "Q3": entity("Isaac Alfasi", "rabbi", ("Q5",), image="Alfasi.jpg"),
    },
    files={
        "Bialik.jpg": commons_file("Bialik.jpg", "Public domain"),
        "Alfasi.jpg": commons_file("Alfasi.jpg", "GFDL"),
        "Bialik_1920.jpg": commons_file("Bialik_1920.jpg", "CC BY-SA 3.0", "Ze'ev Aleksandrowicz"),
    },
)


def test_lists_candidates_by_both_names_without_names_or_disambiguations() -> None:
    found = candidates(BIALIK, WIKIMEDIA)

    assert found == [
        {
            "id": "Q359705",
            "label": "Hayim Nahman Bialik",
            "description": "Hebrew poet",
            "person": True,
            "born": "+1873-01-09",
            "died": None,
            "image": "Bialik.jpg",
        }
    ]
    # The Hebrew heading is "surname, given name", so it's searched in the usual order.
    assert ("חיים נחמן ביאליק", "he") in WIKIMEDIA.searched


def test_searches_without_titles() -> None:
    assert [c["id"] for c in candidates(ALFASI, WIKIMEDIA)] == ["Q3"]
    assert ("Isaac Alfasi", "en") in WIKIMEDIA.searched
    assert ("יצחק אלפסי", "he") in WIKIMEDIA.searched


def test_searches_only_names_left_after_taking_out_titles() -> None:
    WIKIMEDIA.searched.clear()

    candidates({"he_name": "הרב", "name": "The Rabbi", "text": "A rabbi."}, WIKIMEDIA)

    assert ("", "he") not in WIKIMEDIA.searched


def test_leaves_a_story_wikidata_fails_on_for_the_next_run(tmp_path: Path) -> None:
    broken = {"he_name": "שבור", "name": "Broken", "text": "A story."}

    pictures = run(tmp_path, [broken, BIALIK], {"Hayim Nahman Bialik": "Q359705"})["pictures"]

    assert set(pictures) == {"ביאליק, חיים נחמן"}


def test_uses_only_licences_whose_terms_a_credit_meets() -> None:
    for licence in ("Public domain", "CC0", "CC BY 4.0", "CC BY-SA 3.0", "No restrictions"):
        assert usable(licence)
    for licence in ("GFDL", "GPL", "CC BY-NC 2.0", "Fair use", None):
        assert not usable(licence)


def run(tmp_path: Path, guide: list[dict], picks: dict[str, str | None], **kwargs) -> dict:
    guide_path, pictures_path = tmp_path / "guide.json", tmp_path / "pictures.json"
    guide_path.write_text(json.dumps({"entries": guide}))
    asked: list[str] = []

    def pick_all(requests: dict[str, dict]) -> dict[str, str | None]:
        asked.extend(requests)
        return {key: picks[request["story"]["name"]] for key, request in requests.items()}

    find_pictures(
        guide_path,
        pictures_path,
        tmp_path / "out",
        WIKIMEDIA,
        pick_all,
        **kwargs,
    )
    return {"pictures": json.loads(pictures_path.read_text())["pictures"], "asked": asked}


def test_crops_the_picked_entrys_picture_and_credits_it(tmp_path: Path) -> None:
    pictures = run(tmp_path, [BIALIK], {"Hayim Nahman Bialik": "Q359705"})["pictures"]

    bialik = pictures["ביאליק, חיים נחמן"]
    sha256 = bialik["picture"]["sha256"]
    assert bialik["wikidata"] == "Q359705"
    assert bialik["picture"] == {
        "sha256": sha256,
        "credit": {
            "author": "Avraham Soskin",
            "licence": "Public domain",
            "licence_url": None,
            "source": "https://commons.wikimedia.org/wiki/File:Bialik.jpg",
        },
    }
    with Image.open(tmp_path / "out" / f"{sha256}.webp") as picture:
        assert (picture.format, picture.size) == ("WEBP", (768, 768))
    assert bialik["picture_size"] == 768


def test_crops_older_pictures_again_at_the_current_size_without_asking_claude(
    tmp_path: Path,
) -> None:
    first = run(tmp_path, [BIALIK, AV], {"Hayim Nahman Bialik": "Q359705", "Av": None})["pictures"]
    pictures_path = tmp_path / "pictures.json"
    older = json.loads(pictures_path.read_text())
    # As a run before pictures were 768 pixels left it.
    del older["pictures"]["ביאליק, חיים נחמן"]["picture_size"]
    older["pictures"]["ביאליק, חיים נחמן"]["picture"]["sha256"] = "old"
    pictures_path.write_text(json.dumps(older))

    again = run(tmp_path, [BIALIK, AV], {})

    assert again["asked"] == []
    bialik = again["pictures"]["ביאליק, חיים נחמן"]
    assert bialik["picture_size"] == 768
    assert bialik["picture"] == first["ביאליק, חיים נחמן"]["picture"]
    assert again["pictures"]["אב"] == first["אב"]


def test_records_stories_with_no_entry_or_no_usable_picture(tmp_path: Path) -> None:
    pictures = run(tmp_path, [AV, ALFASI], {"Av": None, "Rabbi Isaac Alfasi": "Q3"})["pictures"]

    assert pictures["אב"]["wikidata"] is None
    assert pictures["אב"]["picture"] is None
    # Alfasi's entry is right, but its picture's licence isn't one the app can meet.
    assert pictures["אלפסי, יצחק, הרב"]["wikidata"] == "Q3"
    assert pictures["אלפסי, יצחק, הרב"]["picture"] is None


def test_asks_only_about_stories_that_changed_or_are_named(tmp_path: Path) -> None:
    first = run(tmp_path, [BIALIK, AV], {"Hayim Nahman Bialik": "Q359705", "Av": None})
    again = run(tmp_path, [BIALIK, AV], {"Hayim Nahman Bialik": "Q359705", "Av": None})
    changed = {**AV, "text": "The fifth month, and the eleventh."}
    later = run(tmp_path, [BIALIK, changed], {"Hayim Nahman Bialik": "Q359705", "Av": None})
    named = run(
        tmp_path,
        [BIALIK, changed],
        {"Hayim Nahman Bialik": "Q359705"},
        names=["Hayim Nahman Bialik"],
    )

    assert len(first["asked"]) == 2
    assert again["asked"] == []
    assert len(later["asked"]) == 1
    assert named["asked"] == []
    assert set(named["pictures"]) == {"ביאליק, חיים נחמן", "אב"}


def test_asks_again_about_a_named_story_when_told_to(tmp_path: Path) -> None:
    run(tmp_path, [BIALIK], {"Hayim Nahman Bialik": "Q359705"})
    again = run(
        tmp_path, [BIALIK], {"Hayim Nahman Bialik": None}, names=["Hayim Nahman Bialik"], again=True
    )

    assert len(again["asked"]) == 1
    assert again["pictures"]["ביאליק, חיים נחמן"]["picture"] is None


def test_frames_a_face_with_room_around_it() -> None:
    # A head and shoulders portrait: the face is a third of the width, near the top.
    box = square_around(600, 800, Box(200, 150, 200, 200))

    assert box.width == box.height
    assert box.left <= 200 - 100 and box.left + box.width >= 400 + 100
    # The face found runs from the eyebrows to the chin, so the forehead and hair need room too.
    assert box.top <= 150 - 140 and box.top + box.height >= 350 + 150
    assert box.left >= 0 and box.top >= 0
    assert box.left + box.width <= 600 and box.top + box.height <= 800


def test_keeps_a_square_inside_the_picture_when_the_face_is_near_an_edge() -> None:
    box = square_around(600, 800, Box(0, 0, 300, 300))

    assert (box.left, box.top) == (0, 0)
    assert box.width <= 600


def test_without_a_face_takes_the_top_of_a_tall_picture_and_the_middle_of_a_wide_one() -> None:
    assert square_around(600, 1000, None) == Box(0, 60, 600, 600)
    assert square_around(1000, 600, None) == Box(200, 0, 600, 600)


def test_makes_a_square_webp() -> None:
    with Image.open(io.BytesIO(square_picture(jpeg(300, 400)))) as picture:
        assert (picture.format, picture.size) == ("WEBP", (768, 768))


def test_review_page_shows_each_picture_with_its_credit(tmp_path: Path) -> None:
    pictures = run(tmp_path, [BIALIK, AV], {"Hayim Nahman Bialik": "Q359705", "Av": None})

    page = review_page([BIALIK, AV], pictures["pictures"])

    assert "Hayim Nahman Bialik" in page
    # The page is on R2 too, in review/, beside app/.
    sha256 = pictures["pictures"]["ביאליק, חיים נחמן"]["picture"]["sha256"]
    assert f'src="../app/pictures/{sha256}.webp"' in page
    assert "Avraham Soskin" in page
    assert "https://www.wikidata.org/wiki/Q359705" in page
    assert "Av" in page and "No picture" in page


def test_uses_the_commons_file_chosen_for_a_story_without_asking_claude(tmp_path: Path) -> None:
    run(tmp_path, [BIALIK], {"Hayim Nahman Bialik": "Q359705"})

    chosen = run(tmp_path, [BIALIK], {}, choices={"ביאליק, חיים נחמן": {"file": "Bialik_1920.jpg"}})

    bialik = chosen["pictures"]["ביאליק, חיים נחמן"]
    assert chosen["asked"] == []
    assert bialik["chosen"] == "Bialik_1920.jpg"
    assert bialik["picture"]["credit"]["source"].endswith("File:Bialik_1920.jpg")
    assert (tmp_path / "out" / f"{bialik['picture']['sha256']}.webp").exists()


def test_a_story_chosen_to_have_no_picture_gets_none(tmp_path: Path) -> None:
    run(tmp_path, [BIALIK], {"Hayim Nahman Bialik": "Q359705"})

    chosen = run(tmp_path, [BIALIK], {}, choices={"ביאליק, חיים נחמן": {"file": None}})

    assert chosen["pictures"]["ביאליק, חיים נחמן"]["picture"] is None


def test_never_asks_claude_about_a_story_with_a_chosen_picture(tmp_path: Path) -> None:
    chosen = run(
        tmp_path, [BIALIK, AV], {"Av": None}, choices={"ביאליק, חיים נחמן": {"file": "Bialik.jpg"}}
    )
    again = run(tmp_path, [BIALIK, AV], {}, choices={"ביאליק, חיים נחמן": {"file": "Bialik.jpg"}})

    assert chosen["asked"] == ["אב"]
    assert chosen["pictures"]["ביאליק, חיים נחמן"]["picture"]["credit"]["licence"] == (
        "Public domain"
    )
    assert again["asked"] == []
    assert again["pictures"] == chosen["pictures"]


def test_looks_for_a_face_in_a_chosen_picture_only_when_the_story_is_about_a_person(
    tmp_path: Path, monkeypatch
) -> None:
    from derech_agav_pipeline.pictures import find

    run(tmp_path, [BIALIK, AV], {"Hayim Nahman Bialik": "Q359705", "Av": "Q2"})
    looked: list[bool] = []
    monkeypatch.setattr(
        find,
        "square_picture",
        lambda p, faces, **kwargs: looked.append(faces) or square_picture(p, faces),
    )

    run(
        tmp_path,
        [BIALIK, AV],
        {},
        choices={"ביאליק, חיים נחמן": {"file": "Bialik_1920.jpg"}, "אב": {"file": "Bialik.jpg"}},
    )

    assert sorted(looked) == [False, True]


def test_crops_only_the_part_of_a_picture_chosen() -> None:
    halves = Image.new("RGB", (800, 400), "red")
    halves.paste("blue", (400, 0, 800, 400))
    out = io.BytesIO()
    halves.save(out, "PNG")

    right = square_picture(out.getvalue(), faces=False, part=(0.5, 0, 0.5, 1))

    with Image.open(io.BytesIO(right)) as picture:
        pixel = picture.convert("RGB").getpixel((10, 10))
    assert isinstance(pixel, tuple)
    red, _, blue = pixel
    assert blue > 200 and red < 50


def test_records_the_part_of_a_chosen_picture_and_crops_again_when_it_changes(
    tmp_path: Path,
) -> None:
    whole = run(tmp_path, [BIALIK], {}, choices={"ביאליק, חיים נחמן": {"file": "Bialik.jpg"}})
    part = {"file": "Bialik.jpg", "part": [0, 0, 0.5, 1]}
    half = run(tmp_path, [BIALIK], {}, choices={"ביאליק, חיים נחמן": part})

    bialik = half["pictures"]["ביאליק, חיים נחמן"]
    assert bialik["part"] == [0, 0, 0.5, 1]
    assert (
        bialik["picture"]["sha256"] != whole["pictures"]["ביאליק, חיים נחמן"]["picture"]["sha256"]
    )


def test_puts_a_see_through_picture_on_white_not_black() -> None:
    drawing = Image.new("RGBA", (400, 400), (0, 0, 0, 0))
    out = io.BytesIO()
    drawing.save(out, "PNG")

    square = square_picture(out.getvalue(), faces=False)

    with Image.open(io.BytesIO(square)) as picture:
        pixel = picture.convert("RGB").getpixel((10, 10))
    assert pixel == (255, 255, 255)


def test_keeps_a_storys_picture_when_its_chosen_file_is_not_on_commons(tmp_path: Path) -> None:
    first = run(tmp_path, [BIALIK], {"Hayim Nahman Bialik": "Q359705"})["pictures"]

    chosen = run(tmp_path, [BIALIK], {}, choices={"ביאליק, חיים נחמן": {"file": "Elsewhere.jpg"}})

    assert chosen["pictures"] == first


def test_keeps_a_storys_picture_when_its_chosen_files_licence_cannot_be_met(tmp_path: Path) -> None:
    first = run(tmp_path, [BIALIK], {"Hayim Nahman Bialik": "Q359705"})["pictures"]

    chosen = run(tmp_path, [BIALIK], {}, choices={"ביאליק, חיים נחמן": {"file": "Alfasi.jpg"}})

    assert chosen["pictures"] == first


def test_uses_a_picture_saved_in_the_repo_with_the_credit_written_for_it(tmp_path: Path) -> None:
    saved = tmp_path / "rylands-haggadah-66.jpg"
    saved.write_bytes(jpeg(400, 500))
    credit = {
        "author": "Rylands Haggadah",
        "licence": "Public domain",
        "licence_url": None,
        "source": "https://www.digitalcollections.manchester.ac.uk/view/MS-HEBREW-00006/66",
    }

    chosen = run(
        tmp_path,
        [BIALIK],
        {},
        choices={
            "ביאליק, חיים נחמן": {"image": str(saved), "part": [0.5, 0, 0.5, 0.4], "credit": credit}
        },
    )
    again = run(
        tmp_path,
        [BIALIK],
        {},
        choices={
            "ביאליק, חיים נחמן": {"image": str(saved), "part": [0.5, 0, 0.5, 0.4], "credit": credit}
        },
    )

    bialik = chosen["pictures"]["ביאליק, חיים נחמן"]
    assert chosen["asked"] == []
    assert bialik["chosen"] == str(saved)
    assert bialik["picture"]["credit"] == credit
    assert (tmp_path / "out" / f"{bialik['picture']['sha256']}.webp").exists()
    assert again["pictures"] == chosen["pictures"]
