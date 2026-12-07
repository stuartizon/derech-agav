"""Fetch Tel Aviv-Yafo's rows of the national street register, and write them as JSON."""

import json
import urllib.parse
import urllib.request
from collections.abc import Callable
from pathlib import Path

# The Population and Immigration Authority's list of streets, with each street's other names,
# on data.gov.il. It's updated daily, for free public use.
SOURCE = "https://data.gov.il/he/datasets/population_authority/israel-streets-synom"
API = "https://data.gov.il/api/3/action/datastore_search"
RESOURCE = "bf185c7f-1a4e-4662-88c5-fa118a244bda"
# Tel Aviv-Yafo's locality code.
TEL_AVIV_YAFO = 5000

type GetJson = Callable[[str], dict]


def fetch_register(out_path: Path, get_json: GetJson | None = None) -> list[dict]:
    """Fetch the city's rows of the register and write them, sorted by code.

    Each row is a code, the street's official code, and a name. The official name is the
    row whose code is the official code. The other rows are other names for that street.
    """
    get_json = get_json or _get_json
    query = {
        "resource_id": RESOURCE,
        "filters": json.dumps({"city_code": str(TEL_AVIV_YAFO)}),
        # Well over the city's 7,500 or so rows, in one request: data.gov.il turns away
        # requests that come too quickly one after another.
        "limit": 20_000,
    }
    response = get_json(f"{API}?{urllib.parse.urlencode(query)}")
    records = response["result"]["records"]
    if len(records) != response["result"]["total"]:
        raise ValueError(f"Got {len(records)} of {response['result']['total']} rows")
    rows = sorted(
        (
            {
                "code": int(record["street_code"]),
                "official_code": int(record["official_code"]),
                "name": " ".join(record["street_name"].split()),
            }
            for record in records
        ),
        key=lambda row: row["code"],
    )
    lines = ",\n".join("    " + json.dumps(row, ensure_ascii=False) for row in rows)
    out_path.parent.mkdir(parents=True, exist_ok=True)
    out_path.write_text(f'{{\n  "source": "{SOURCE}",\n  "rows": [\n{lines}\n  ]\n}}\n')
    return rows


def _get_json(url: str) -> dict:
    request = urllib.request.Request(url, headers={"User-Agent": "DerechAgavPipeline/0.1"})
    with urllib.request.urlopen(request, timeout=120) as response:
        return json.load(response)
