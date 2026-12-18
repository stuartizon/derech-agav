"""Tests for reading files from Wikimedia Commons."""

from derech_agav_pipeline.images.wikimedia import Wikimedia


def info(name: str) -> dict:
    return {
        "imageinfo": [
            {
                "url": f"https://upload.wikimedia.org/{name}",
                "descriptionurl": f"https://commons.wikimedia.org/wiki/File:{name}",
                "extmetadata": {"LicenseShortName": {"value": "Public domain"}},
            }
        ]
    }


class AnsweringWikimedia(Wikimedia):
    """Commons, answering as its API does for a file renamed since, and one spelled with spaces."""

    def _api(self, host: str, **params: object) -> dict:
        return {
            "query": {
                "normalized": [
                    {"from": "File:Old_name.jpg", "to": "File:Old name.jpg"},
                    {"from": "File:Bialik_1920.jpg", "to": "File:Bialik 1920.jpg"},
                ],
                "redirects": [{"from": "File:Old name.jpg", "to": "File:New name.jpg"}],
                "pages": {
                    "1": {"title": "File:New name.jpg", **info("New_name.jpg")},
                    "2": {"title": "File:Bialik 1920.jpg", **info("Bialik_1920.jpg")},
                    "-1": {"title": "File:Gone.jpg", "missing": ""},
                },
            }
        }


def test_finds_files_by_the_names_given_following_renames() -> None:
    found = AnsweringWikimedia().files(["Old_name.jpg", "Bialik_1920.jpg", "Gone.jpg"])

    assert set(found) == {"Old_name.jpg", "Bialik_1920.jpg"}
    assert found["Old_name.jpg"]["page"] == "https://commons.wikimedia.org/wiki/File:New_name.jpg"
