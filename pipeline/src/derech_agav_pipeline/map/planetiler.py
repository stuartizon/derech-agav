"""Find Planetiler, the tool that builds the vector tiles.

The pipeline's Docker image pins Planetiler's version and sets PLANETILER_JAR.
"""

import os
from pathlib import Path


def planetiler_jar() -> Path:
    """The path of the Planetiler jar, from the PLANETILER_JAR environment variable."""
    path = os.environ.get("PLANETILER_JAR")
    if not path or not Path(path).is_file():
        raise RuntimeError(
            "PLANETILER_JAR isn't set to the Planetiler jar. Run the pipeline through Docker "
            "Compose, for example: docker compose run --rm pipeline uv run build-map ..."
        )
    return Path(path)
