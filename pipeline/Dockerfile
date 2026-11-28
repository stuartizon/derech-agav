# The pipeline's whole environment: Python, uv, Java and Planetiler, pinned.
# Run it through docker-compose.yml at the root of the repo; see pipeline/README.md.

FROM eclipse-temurin:21-jre AS java

# The full image rather than slim, because pyright's Node needs libraries slim leaves out.
FROM python:3.13

# Java, for Planetiler.
ENV JAVA_HOME=/opt/java/openjdk
ENV PATH="${JAVA_HOME}/bin:${PATH}"
COPY --from=java ${JAVA_HOME} ${JAVA_HOME}

# Planetiler builds the map's vector tiles. To upgrade, change the version and checksum.
ARG PLANETILER_VERSION=0.10.2
ARG PLANETILER_SHA256=f310bd0413e2e4512b27f4046d418664e8e1d3bf31603c2a70e23de06c167e4d
ADD --checksum=sha256:${PLANETILER_SHA256} \
    https://github.com/onthegomap/planetiler/releases/download/v${PLANETILER_VERSION}/planetiler.jar \
    /opt/planetiler/planetiler.jar
ENV PLANETILER_JAR=/opt/planetiler/planetiler.jar

ARG UV_VERSION=0.11.32
RUN pip install --no-cache-dir "uv==${UV_VERSION}"

# Dependencies live in the image, outside the source folder that compose mounts over /repo.
ENV UV_PROJECT_ENVIRONMENT=/opt/venv \
    UV_LINK_MODE=copy \
    UV_PYTHON_DOWNLOADS=never
WORKDIR /repo/pipeline
COPY pyproject.toml uv.lock .python-version ./
# Running pyright once downloads its Node into the image.
RUN uv sync --locked --no-install-project \
    && /opt/venv/bin/pyright --version
