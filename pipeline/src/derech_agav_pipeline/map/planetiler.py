"""Download a pinned release of Planetiler, the tool that builds the vector tiles."""

import hashlib
import urllib.request
from pathlib import Path

VERSION = "0.10.2"
SHA256 = "f310bd0413e2e4512b27f4046d418664e8e1d3bf31603c2a70e23de06c167e4d"
URL = f"https://github.com/onthegomap/planetiler/releases/download/v{VERSION}/planetiler.jar"
CACHE_DIR = Path.home() / ".cache" / "derech-agav"


def planetiler_jar() -> Path:
    """The path of the Planetiler jar, downloading and checking it if needed."""
    jar = CACHE_DIR / f"planetiler-{VERSION}.jar"
    if jar.exists() and _sha256(jar) == SHA256:
        return jar
    CACHE_DIR.mkdir(parents=True, exist_ok=True)
    partial = jar.with_suffix(".part")
    urllib.request.urlretrieve(URL, partial)
    if _sha256(partial) != SHA256:
        partial.unlink()
        raise RuntimeError(f"Planetiler download from {URL} doesn't match its pinned checksum")
    partial.rename(jar)
    return jar


def _sha256(path: Path) -> str:
    digest = hashlib.sha256()
    with path.open("rb") as f:
        for chunk in iter(lambda: f.read(1 << 20), b""):
            digest.update(chunk)
    return digest.hexdigest()
