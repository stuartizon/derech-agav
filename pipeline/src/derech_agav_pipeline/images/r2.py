"""Upload a story's picture to Cloudflare R2, through Cloudflare's API.

R2 has an S3 interface too, which CI uses. The API needs only one token, in a header, so a cloud
session can use it without ever seeing it.
"""

import os
import urllib.request

# Which account and bucket the files the app downloads are in. Neither is a secret.
_BUCKET = (
    "https://api.cloudflare.com/client/v4/accounts/fe4f7d1b36caddb6f55829a6e485c3d1"
    "/r2/buckets/derech-agav/objects"
)


def upload_request(name: str, picture: bytes, token: str) -> urllib.request.Request:
    """The request that puts the picture where the app looks for it, app/images/<name>."""
    return urllib.request.Request(
        f"{_BUCKET}/app/images/{name}",
        data=picture,
        method="PUT",
        headers={
            "Authorization": f"Bearer {token}",
            "Content-Type": "image/webp",
            # A name always holds the same bytes, so it can be kept for good.
            "Cache-Control": "public, max-age=31536000, immutable",
            "User-Agent": "add-image",
        },
    )


def upload(name: str, picture: bytes) -> None:
    """Upload the picture, with the token in CLOUDFLARE_API_TOKEN. Fails if it can't."""
    token = os.environ.get("CLOUDFLARE_API_TOKEN")
    if not token:
        raise SystemExit("Set CLOUDFLARE_API_TOKEN to a token that can edit R2")
    with urllib.request.urlopen(upload_request(name, picture, token), timeout=60):
        pass
