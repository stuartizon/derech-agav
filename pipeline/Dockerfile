# The pipeline's Python environment: Python, uv and the locked dependencies.
# Planetiler runs in its own container; see docker-compose.yml.
# Run it through docker-compose.yml at the root of the repo; see pipeline/README.md.

# The full image rather than slim, because pyright's Node needs libraries slim leaves out.
# This sets the Python version; pyproject.toml only says the lowest it supports.
FROM python:3.13

# Poppler's pdftotext reads the PDF of the streets named since 2005, and ffmpeg encodes the
# recordings.
RUN apt-get update \
    && apt-get install -y --no-install-recommends poppler-utils ffmpeg \
    && rm -rf /var/lib/apt/lists/*

ARG UV_VERSION=0.11.32
RUN pip install --no-cache-dir "uv==${UV_VERSION}"

# Dependencies live in the image, outside the source folder that compose mounts over /repo.
ENV UV_PROJECT_ENVIRONMENT=/opt/venv \
    UV_LINK_MODE=copy \
    UV_PYTHON_DOWNLOADS=never
WORKDIR /repo/pipeline
COPY pyproject.toml uv.lock ./
# Running pyright once downloads its Node into the image.
RUN uv sync --locked --no-install-project \
    && /opt/venv/bin/pyright --version
