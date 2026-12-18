"""Tests for finding an image for each story on Wikidata and Wikimedia Commons."""

import io
import json
from pathlib import Path

from PIL import Image

from derech_agav_pipeline.images.find import candidates, find_images, usable
from derech_agav_pipeline.images.wikimedia import WikimediaError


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


class FakeWikimedia:
    """Wikidata and Commons, answering from these dictionaries, and noting what was searched."""

    def __init__(self, found: dict[str, list[str]], entities: dict[str, dict], files: dict) -> None:
        self.found, self.entities_by_id, self.commons = found, entities, files
        self.searched: list[tuple[str, str]] = []
        self.files_asked: list[list[str]] = []
        self.downloaded: list[str] = []

    def search(self, text: str, language: str) -> list[str]:
        self.searched.append((text, language))
        if text == "Broken":
            raise WikimediaError("Wikidata said: internal_api_error")
        return self.found.get(text, [])

    def entities(self, ids: list[str]) -> dict[str, dict]:
        return {i: self.entities_by_id[i] for i in ids}

    def files(self, names: list[str]) -> dict[str, dict]:
        self.files_asked.append(names)
        return {name: self.commons[name] for name in names if name in self.commons}

    def download(self, url: str) -> bytes:
        self.downloaded.append(url)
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


def fake_wikimedia() -> FakeWikimedia:
    return FakeWikimedia(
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
            "Bialik_1920.jpg": commons_file(
                "Bialik_1920.jpg", "CC BY-SA 3.0", "Ze'ev Aleksandrowicz"
            ),
        },
    )


WIKIMEDIA = fake_wikimedia()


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


def test_uses_only_licences_whose_terms_a_credit_meets() -> None:
    for licence in ("Public domain", "CC0", "CC BY 4.0", "CC BY-SA 3.0", "No restrictions"):
        assert usable(licence)
    for licence in ("GFDL", "GPL", "CC BY-NC 2.0", "Fair use", None):
        assert not usable(licence)


def run(tmp_path: Path, guide: list[dict], picks: dict[str, str | None], **kwargs) -> dict:
    guide_path, images_path = tmp_path / "guide.json", tmp_path / "images.json"
    guide_path.write_text(json.dumps({"entries": guide}))
    asked: list[str] = []

    def pick_all(requests: dict[str, dict]) -> dict[str, str | None]:
        asked.extend(requests)
        return {key: picks[request["story"]["name"]] for key, request in requests.items()}

    wikimedia = kwargs.pop("wikimedia", WIKIMEDIA)
    added = find_images(guide_path, images_path, wikimedia, pick_all, **kwargs)
    images = json.loads(images_path.read_text())["images"]
    return {"images": images, "added": added, "asked": asked}


def test_adds_the_picked_entrys_picture_with_the_storys_name(tmp_path: Path) -> None:
    found = run(tmp_path, [BIALIK], {"Hayim Nahman Bialik": "Q359705"})

    assert found["images"] == {
        "ביאליק, חיים נחמן": {"name": "Hayim Nahman Bialik", "file": "Bialik.jpg"}
    }
    assert found["added"] == found["images"]


def test_writes_a_commons_file_name_with_underscores_for_spaces(tmp_path: Path) -> None:
    rachel = {"he_name": "רחל", "name": "Rachel", "text": "Poet."}
    wikimedia = fake_wikimedia()
    wikimedia.found["Rachel"] = ["Q4"]
    wikimedia.entities_by_id["Q4"] = entity("Rachel", "poet", ("Q5",), image="Rachel Bluwstein.jpg")
    wikimedia.commons["Rachel Bluwstein.jpg"] = commons_file("Rachel Bluwstein.jpg", "CC0")

    found = run(tmp_path, [rachel], {"Rachel": "Q4"}, wikimedia=wikimedia)

    assert found["images"]["רחל"]["file"] == "Rachel_Bluwstein.jpg"


def test_leaves_out_stories_with_no_entry_or_no_usable_picture(tmp_path: Path) -> None:
    found = run(tmp_path, [AV, ALFASI], {"Av": None, "Rabbi Isaac Alfasi": "Q3"})

    # Alfasi's entry is right, but its picture's licence isn't one the app can meet.
    assert found["images"] == {}


def test_asks_only_about_stories_not_in_the_file_and_keeps_its_entries(tmp_path: Path) -> None:
    (tmp_path / "images.json").write_text(
        json.dumps({"images": {"ביאליק, חיים נחמן": {"name": "Bialik", "file": "Bialik_1920.jpg"}}})
    )

    found = run(tmp_path, [BIALIK, AV], {"Av": None})

    assert found["asked"] == ["אב"]
    assert found["images"] == {"ביאליק, חיים נחמן": {"name": "Bialik", "file": "Bialik_1920.jpg"}}


def test_asks_again_about_a_story_with_no_image_on_the_next_run(tmp_path: Path) -> None:
    run(tmp_path, [AV], {"Av": None})

    assert run(tmp_path, [AV], {"Av": None})["asked"] == ["אב"]


def test_asks_only_about_the_named_stories(tmp_path: Path) -> None:
    found = run(tmp_path, [BIALIK, AV], {"Av": None}, names=["Av"])

    assert found["asked"] == ["אב"]


def test_leaves_a_story_wikidata_fails_on_for_the_next_run(tmp_path: Path) -> None:
    broken = {"he_name": "שבור", "name": "Broken", "text": "A story."}

    found = run(tmp_path, [broken, BIALIK], {"Hayim Nahman Bialik": "Q359705"})

    assert set(found["images"]) == {"ביאליק, חיים נחמן"}


def test_writes_the_images_in_the_guides_order(tmp_path: Path) -> None:
    (tmp_path / "images.json").write_text(
        json.dumps({"images": {"ביאליק, חיים נחמן": {"name": "Bialik", "file": "Bialik.jpg"}}})
    )
    wikimedia = fake_wikimedia()
    wikimedia.found["Av"] = ["Q5"]
    wikimedia.entities_by_id["Q5"] = entity("Av", "month", ("Q6",), image="Bialik_1920.jpg")

    found = run(tmp_path, [AV, BIALIK], {"Av": "Q5"}, wikimedia=wikimedia)

    assert list(found["images"]) == ["אב", "ביאליק, חיים נחמן"]
