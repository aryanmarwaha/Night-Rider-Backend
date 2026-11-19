FROM alpine/minio:RELEASE.2025-10-15T17-29-55Z

# The image runs MinIO as the non-root "minio" user, but /data (its VOLUME) would be created owned by root,
# so MinIO can't write to it. Create it owned by minio here: a new named volume mounted at /data copies this
# ownership on first use.
USER root
RUN mkdir -p /data && chown -R minio:minio /data
USER minio

CMD ["server", "/data", "--console-address", ":9001"]
