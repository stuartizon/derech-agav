"""Tests for uploading a picture to R2 through Cloudflare's API."""

from derech_agav_pipeline.images.r2 import upload_request


def test_puts_the_picture_where_the_app_looks_for_it_and_lets_it_be_kept_for_good() -> None:
    request = upload_request("a1.webp", b"picture", token="secret")

    assert request.method == "PUT"
    assert request.full_url.startswith("https://api.cloudflare.com/client/v4/accounts/")
    assert request.full_url.endswith("/r2/buckets/derech-agav/objects/app/images/a1.webp")
    assert request.data == b"picture"
    assert request.get_header("Authorization") == "Bearer secret"
    assert request.get_header("Content-type") == "image/webp"
    # A name always holds the same bytes.
    assert request.get_header("Cache-control") == "public, max-age=31536000, immutable"
