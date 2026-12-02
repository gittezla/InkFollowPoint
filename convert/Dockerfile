# inkfollowpoint-convert as a small container: standard library only, no network needed at run time.
#   docker build -t inkfollowpoint-convert convert/
#   docker run --rm --network none -v /path/to/books:/books inkfollowpoint-convert /books
FROM python:3.12.16-alpine

LABEL org.opencontainers.image.title="inkfollowpoint-convert" \
      org.opencontainers.image.description="Reader EPUB with a sentence time table from a Storyteller readaloud EPUB" \
      org.opencontainers.image.licenses="MIT"

ENV PYTHONDONTWRITEBYTECODE=1 PYTHONUNBUFFERED=1 PYTHONPATH=/app
WORKDIR /app
COPY inkfollowpoint_convert /app/inkfollowpoint_convert
COPY tests /app/tests
RUN python -m unittest discover -s tests -t . && rm -rf /app/tests \
    && chmod -R a+rX,go-w /app \
    && adduser -D -H -u 10010 convert
USER 10010
ENTRYPOINT ["python", "-m", "inkfollowpoint_convert"]
CMD ["--help"]
