"""Tests for the name each story is sorted by in My Tel Aviv."""

import pytest

from derech_agav_pipeline.stories.sort_name import sort_name


@pytest.mark.parametrize(
    ("name", "expected"),
    [
        ("Meir Dizengoff", "Dizengoff, Meir"),
        ("Hayim Nahman Bialik", "Bialik, Hayim Nahman"),
        ("S. Ansky", "Ansky, S."),
        ("Dr. Theodor Herzl", "Herzl, Theodor"),
        ("Rabbi Dr. Isaac Herzog", "Herzog, Isaac"),
        ("Chief Inspector Ofer Cohen", "Cohen, Ofer"),
        ("Dr. Jacob Bernstein-Cohen", "Bernstein-Cohen, Jacob"),
        ("Yehuda and Noah Mozes", "Mozes, Yehuda and Noah"),
        ("David Rotlevy, Adv.", "Rotlevy, David"),
    ],
)
def test_sorts_people_by_surname(name: str, expected: str) -> None:
    assert sort_name(name, person=True) == expected


@pytest.mark.parametrize(
    ("name", "expected"),
    [
        ("David Ben Gurion", "Ben Gurion, David"),
        ("Rabbi Meir Bar Ilan", "Bar Ilan, Meir"),
        ("Yocheved Bat Miriam", "Bat Miriam, Yocheved"),
        ("Avraham Even Shoshan", "Even Shoshan, Avraham"),
    ],
)
def test_keeps_a_surname_of_more_than_one_word_together(name: str, expected: str) -> None:
    assert sort_name(name, person=True) == expected


def test_puts_a_small_word_before_the_surname_after_the_given_name() -> None:
    assert sort_name("Baron Edmond de Rothschild", person=True) == "Rothschild, Edmond de"


def test_keeps_a_capitalized_small_word_with_the_surname() -> None:
    assert sort_name("Fiorello La Guardia", person=True) == "La Guardia, Fiorello"


@pytest.mark.parametrize(
    ("name", "expected"),
    [
        ("Immanuel of Rome", "Immanuel of Rome"),
        ("Klonimus ben Klonimus", "Klonimus ben Klonimus"),
        ("Moses ibn Ezra", "Moses ibn Ezra"),
        ("Ibn Rushd", "Ibn Rushd"),
        ("Yehuda HaLevi", "Yehuda HaLevi"),
        ("Rav Hai Gaon", "Hai Gaon"),
        ("King George V", "George V"),
        ("Rabbenu Chananel", "Chananel"),
        ("Lord Balfour", "Balfour"),
        ("Plato", "Plato"),
    ],
)
def test_sorts_people_known_by_their_given_name_by_it(name: str, expected: str) -> None:
    assert sort_name(name, person=True) == expected


@pytest.mark.parametrize(
    ("name", "expected"),
    [
        ("Rabbi Akiva", "Akiva"),
        ("Rabbi Elazar ben Azariah", "Elazar ben Azariah"),
        ("King David", "David"),
        ("Cheshvan", "Cheshvan"),
        ("Bnei Brak", "Bnei Brak"),
        ("Diligent", "Diligent"),
        ("The Kuzari", "Kuzari"),
        ("The Rabbi of Bacharach", "Rabbi of Bacharach"),
        # Rav HaChovel is a ship's captain, not a rabbi.
        ("Rav HaChovel", "Rav HaChovel"),
    ],
)
def test_sorts_everything_else_by_its_name_without_a_title(name: str, expected: str) -> None:
    assert sort_name(name, person=False) == expected
